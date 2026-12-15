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
import kr.modusplant.infrastructure.prohibitedword.exception.NotAllowedAutoReportException;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoReportEntity;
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
public class AutoReportJpaStore {
    private final PostJpaRepository postJpaRepository;
    private final PostAutoReportJpaRepository postAutoReportJpaRepository;
    private final CommentAutoReportJpaRepository commentAutoReportJpaRepository;
    private final PostAbuseReportDashboardJpaRepository postAbuseReportDashboardJpaRepository;
    private final CommentAbuseReportDashboardJpaRepository commentAbuseReportDashboardJpaRepository;

    public void autoReportPostAbuse(ActivitySubjectPostId postId, ProhibitedWordDetectionResult detectionResult) {
        if (detectionResult.isDisabled()) {
            throw new NotAllowedAutoReportException();
        }
        String postUlid = postId.getValue();
        LocalDateTime detectedAt = detectionResult.getDetectedAt();
        Optional<PostAutoReportEntity> optionalAutoReportEntity = postAutoReportJpaRepository.findById(postUlid);
        if (optionalAutoReportEntity.isPresent() && optionalAutoReportEntity.get().getDetectedAt().isAfter(detectedAt)) {
            return;
        }
        if (detectionResult.isReportable()) {
            PostAutoReportEntity postAutoReportEntity = optionalAutoReportEntity
                    .orElseGet(() -> PostAutoReportEntity.builder().postUlid(postUlid).build());
            savePostAutoReport(postAutoReportEntity, detectionResult, detectedAt);
            markPostDashboard(postUlid, detectedAt);
        } else if (optionalAutoReportEntity.isPresent()) {
            postAutoReportJpaRepository.delete(optionalAutoReportEntity.get());
            unmarkOrDeletePostDashboard(postUlid);
        }
    }

    public void autoReportCommentAbuse(ActivitySubjectCommentId commentId, ProhibitedWordDetectionResult detectionResult) {
        if (detectionResult.isDisabled()) {
            throw new NotAllowedAutoReportException();
        }
        String postUlid = commentId.getActivitySubjectPostId().getValue();
        String path = commentId.getActivitySubjectCommentPath().getValue();
        LocalDateTime detectedAt = detectionResult.getDetectedAt();
        Optional<CommentAutoReportEntity> optionalAutoReportEntity =
                commentAutoReportJpaRepository.findById(new CommentAutoReportCompositeKey(postUlid, path));
        if (optionalAutoReportEntity.isPresent() && optionalAutoReportEntity.get().getDetectedAt().isAfter(detectedAt)) {
            return;
        }
        if (detectionResult.isReportable()) {
            CommentAutoReportEntity commentAutoReportEntity = optionalAutoReportEntity
                    .orElseGet(() -> CommentAutoReportEntity.builder().postUlid(postUlid).path(path).build());
            saveCommentAutoReport(commentAutoReportEntity, detectionResult, detectedAt);
            markCommentDashboard(postUlid, path, detectedAt);
        } else if (optionalAutoReportEntity.isPresent()) {
            commentAutoReportJpaRepository.delete(optionalAutoReportEntity.get());
            unmarkOrDeleteCommentDashboard(postUlid, path);
        }
    }

    private void savePostAutoReport(PostAutoReportEntity postAutoReportEntity,
                                    ProhibitedWordDetectionResult detectionResult, LocalDateTime detectedAt) {
        List<MatchedWordEntityRecord> matchedWords = getMatchedWordEntityRecords(detectionResult.getMatches());
        postAutoReportEntity.overwriteDetectionFields(detectionResult.getScore(), matchedWords, detectedAt);
        postAutoReportJpaRepository.save(postAutoReportEntity);
    }

    private void saveCommentAutoReport(CommentAutoReportEntity commentAutoReportEntity,
                                       ProhibitedWordDetectionResult detectionResult, LocalDateTime detectedAt) {
        List<MatchedWordEntityRecord> matchedWords = getMatchedWordEntityRecords(detectionResult.getMatches());
        commentAutoReportEntity.overwriteDetectionFields(detectionResult.getScore(), matchedWords, detectedAt);
        commentAutoReportJpaRepository.save(commentAutoReportEntity);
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

    private static List<MatchedWordEntityRecord> getMatchedWordEntityRecords(List<ProhibitedWordMatch> matches) {
        Map<String, Set<OriginalSpan>> keywordSpansMap = new LinkedHashMap<>();
        for (ProhibitedWordMatch match : matches) {
            keywordSpansMap.computeIfAbsent(match.keyword(), keyword -> new HashSet<>())
                    .add(new OriginalSpan(match.originalStart(), match.originalEnd()));
        }
        return keywordSpansMap.entrySet().stream()
                .map(entry -> new MatchedWordEntityRecord(entry.getKey(), entry.getValue().size()))
                .toList();
    }

    private record OriginalSpan(int start, int end) {
    }
}
