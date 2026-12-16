package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentId;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectPostId;
import kr.modusplant.domains.member.framework.outbound.jpa.compositekey.CommentAbuseReportDashboardCompositeKey;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.CommentAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.PostAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.CommentAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.PostAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordDetectionResult;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordMatch;
import kr.modusplant.infrastructure.prohibitedword.exception.NotAllowedAutoAbuseReportException;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoAbuseReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.record.MatchedWordEntityRecord;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;

import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_COMMENT_ABUSE_REPORT_DASHBOARD;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_POST_ABUSE_REPORT_DASHBOARD;
import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_POST;

@Repository
@RequiredArgsConstructor
public class AutoAbuseReportJpaStore {
    private final PostJpaRepository postJpaRepository;
    private final PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository;
    private final CommentAutoAbuseReportJpaRepository commentAutoAbuseReportJpaRepository;
    private final PostAbuseReportDashboardJpaRepository postAbuseReportDashboardJpaRepository;
    private final CommentAbuseReportDashboardJpaRepository commentAbuseReportDashboardJpaRepository;

    public void autoReportPostAbuse(ActivitySubjectPostId postId, ProhibitedWordDetectionResult detectionResult) {
        if (detectionResult.isDisabled()) {
            throw new NotAllowedAutoAbuseReportException();
        }
        String postUlid = postId.getValue();
        LocalDateTime detectedAt = detectionResult.getDetectedAt();
        Optional<PostAutoAbuseReportEntity> optionalAutoAbuseReportEntity = postAutoAbuseReportJpaRepository.findById(postUlid);
        if (optionalAutoAbuseReportEntity.isPresent() && optionalAutoAbuseReportEntity.get().getDetectedAt().isAfter(detectedAt)) {
            return;
        }
        if (detectionResult.isReportable()) {
            PostAutoAbuseReportEntity postAutoAbuseReportEntity = optionalAutoAbuseReportEntity
                    .orElseGet(() -> PostAutoAbuseReportEntity.builder().postUlid(postUlid).build());
            savePostAutoAbuseReport(postAutoAbuseReportEntity, detectionResult, detectedAt);
            markPostDashboard(postUlid, detectedAt);
        } else if (optionalAutoAbuseReportEntity.isPresent()) {
            postAutoAbuseReportJpaRepository.delete(optionalAutoAbuseReportEntity.get());
            unmarkOrDeletePostDashboard(postUlid);
        }
    }

    public void autoReportCommentAbuse(ActivitySubjectCommentId commentId, ProhibitedWordDetectionResult detectionResult) {
        if (detectionResult.isDisabled()) {
            throw new NotAllowedAutoAbuseReportException();
        }
        String postUlid = commentId.getActivitySubjectPostId().getValue();
        String path = commentId.getActivitySubjectCommentPath().getValue();
        LocalDateTime detectedAt = detectionResult.getDetectedAt();
        Optional<CommentAutoAbuseReportEntity> optionalAutoAbuseReportEntity =
                commentAutoAbuseReportJpaRepository.findById(new CommentAutoAbuseReportCompositeKey(postUlid, path));
        if (optionalAutoAbuseReportEntity.isPresent() && optionalAutoAbuseReportEntity.get().getDetectedAt().isAfter(detectedAt)) {
            return;
        }
        if (detectionResult.isReportable()) {
            CommentAutoAbuseReportEntity commentAutoAbuseReportEntity = optionalAutoAbuseReportEntity
                    .orElseGet(() -> CommentAutoAbuseReportEntity.builder().postUlid(postUlid).path(path).build());
            saveCommentAutoAbuseReport(commentAutoAbuseReportEntity, detectionResult, detectedAt);
            markCommentDashboard(postUlid, path, detectedAt);
        } else if (optionalAutoAbuseReportEntity.isPresent()) {
            commentAutoAbuseReportJpaRepository.delete(optionalAutoAbuseReportEntity.get());
            unmarkOrDeleteCommentDashboard(postUlid, path);
        }
    }

    private void savePostAutoAbuseReport(PostAutoAbuseReportEntity postAutoAbuseReportEntity,
                                         ProhibitedWordDetectionResult detectionResult, LocalDateTime detectedAt) {
        List<MatchedWordEntityRecord> matchedWords = getMatchedWordEntityRecords(detectionResult.getMatches());
        postAutoAbuseReportEntity.overwriteDetectionFields(detectionResult.getScore(), matchedWords, detectedAt);
        postAutoAbuseReportJpaRepository.save(postAutoAbuseReportEntity);
    }

    private void saveCommentAutoAbuseReport(CommentAutoAbuseReportEntity commentAutoAbuseReportEntity,
                                            ProhibitedWordDetectionResult detectionResult, LocalDateTime detectedAt) {
        List<MatchedWordEntityRecord> matchedWords = getMatchedWordEntityRecords(detectionResult.getMatches());
        commentAutoAbuseReportEntity.overwriteDetectionFields(detectionResult.getScore(), matchedWords, detectedAt);
        commentAutoAbuseReportJpaRepository.save(commentAutoAbuseReportEntity);
    }

    private void markPostDashboard(String postUlid, LocalDateTime detectedAt) {
        PostAbuseReportDashboardEntity dashboardEntity = postAbuseReportDashboardJpaRepository.findById(postUlid)
                .orElseGet(() -> PostAbuseReportDashboardEntity.builder()
                        .post(postJpaRepository.findByUlid(postUlid)
                                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_POST, "post")))
                        .reportCount(0)
                        .build());
        dashboardEntity.markAsAutoDetected(detectedAt);
        postAbuseReportDashboardJpaRepository.save(dashboardEntity);
    }

    private void markCommentDashboard(String postUlid, String path, LocalDateTime detectedAt) {
        CommentAbuseReportDashboardEntity dashboardEntity = commentAbuseReportDashboardJpaRepository
                .findById(new CommentAbuseReportDashboardCompositeKey(postUlid, path))
                .orElseGet(() -> CommentAbuseReportDashboardEntity.builder()
                        .postUlid(postUlid)
                        .path(path)
                        .reportCount(0)
                        .build());
        dashboardEntity.markAsAutoDetected(detectedAt);
        commentAbuseReportDashboardJpaRepository.save(dashboardEntity);
    }

    private void unmarkOrDeletePostDashboard(String postUlid) {
        PostAbuseReportDashboardEntity dashboardEntity = postAbuseReportDashboardJpaRepository.findById(postUlid)
                .orElseThrow(() -> new NotFoundEntityException(
                        NOT_FOUND_POST_ABUSE_REPORT_DASHBOARD, "postAbuseReportDashboard"));
        if (dashboardEntity.getReportCount() == 0) {
            postAbuseReportDashboardJpaRepository.delete(dashboardEntity);
        } else {
            dashboardEntity.unmarkAsAutoDetected();
            postAbuseReportDashboardJpaRepository.save(dashboardEntity);
        }
    }

    private void unmarkOrDeleteCommentDashboard(String postUlid, String path) {
        CommentAbuseReportDashboardEntity dashboardEntity = commentAbuseReportDashboardJpaRepository
                .findById(new CommentAbuseReportDashboardCompositeKey(postUlid, path))
                .orElseThrow(() -> new NotFoundEntityException(
                        NOT_FOUND_COMMENT_ABUSE_REPORT_DASHBOARD, "commentAbuseReportDashboard"));
        if (dashboardEntity.getReportCount() == 0) {
            commentAbuseReportDashboardJpaRepository.delete(dashboardEntity);
        } else {
            dashboardEntity.unmarkAsAutoDetected();
            commentAbuseReportDashboardJpaRepository.save(dashboardEntity);
        }
    }

    private static List<MatchedWordEntityRecord> getMatchedWordEntityRecords(List<List<ProhibitedWordMatch>> matches) {
        Map<String, Set<TextOriginalSpan>> keywordSpansMap = new LinkedHashMap<>();
        for (int textIndex = 0; textIndex < matches.size(); textIndex++) {
            for (ProhibitedWordMatch match : matches.get(textIndex)) {
                keywordSpansMap.computeIfAbsent(match.keyword(), keyword -> new HashSet<>())
                        .add(new TextOriginalSpan(textIndex, match.originalStart(), match.originalEnd()));
            }
        }
        return keywordSpansMap.entrySet().stream()
                .map(entry -> new MatchedWordEntityRecord(entry.getKey(), entry.getValue().size()))
                .toList();
    }

    private record TextOriginalSpan(int textIndex, int start, int end) {
    }
}
