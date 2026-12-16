package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.domains.member.framework.outbound.jpa.compositekey.CommentAbuseReportDashboardCompositeKey;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.CommentAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.PostAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.CommentAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.PostAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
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

    public void autoReportPostAbuse(String postUlid, ProhibitedWordAnalysisResult analysisResult, boolean isMaskCharacterPresent) {
        LocalDateTime analyzedAt = analysisResult.analyzedAt();
        Optional<PostAutoAbuseReportEntity> optionalAutoAbuseReportEntity = postAutoAbuseReportJpaRepository.findById(postUlid);
        if (optionalAutoAbuseReportEntity.isPresent() && optionalAutoAbuseReportEntity.get().getAnalyzedAt().isAfter(analyzedAt)) {
            return;
        }
        if (analysisResult.isReportable()) {
            PostAutoAbuseReportEntity postAutoAbuseReportEntity = optionalAutoAbuseReportEntity
                    .orElseGet(() -> PostAutoAbuseReportEntity.builder().postUlid(postUlid).build());
            savePostAutoAbuseReport(postAutoAbuseReportEntity, analysisResult, analyzedAt);
            markPostDashboard(postUlid, analyzedAt);
        } else if (optionalAutoAbuseReportEntity.isPresent() && !isMaskCharacterPresent) {
            postAutoAbuseReportJpaRepository.delete(optionalAutoAbuseReportEntity.get());
            unmarkOrDeletePostDashboard(postUlid);
        }
    }

    public void autoReportCommentAbuse(String postUlid, String path,
                                       ProhibitedWordAnalysisResult analysisResult, boolean isMaskCharacterPresent) {
        LocalDateTime analyzedAt = analysisResult.analyzedAt();
        Optional<CommentAutoAbuseReportEntity> optionalAutoAbuseReportEntity =
                commentAutoAbuseReportJpaRepository.findById(new CommentAutoAbuseReportCompositeKey(postUlid, path));
        if (optionalAutoAbuseReportEntity.isPresent() && optionalAutoAbuseReportEntity.get().getAnalyzedAt().isAfter(analyzedAt)) {
            return;
        }
        if (analysisResult.isReportable()) {
            CommentAutoAbuseReportEntity commentAutoAbuseReportEntity = optionalAutoAbuseReportEntity
                    .orElseGet(() -> CommentAutoAbuseReportEntity.builder().postUlid(postUlid).path(path).build());
            saveCommentAutoAbuseReport(commentAutoAbuseReportEntity, analysisResult, analyzedAt);
            markCommentDashboard(postUlid, path, analyzedAt);
        } else if (optionalAutoAbuseReportEntity.isPresent() && !isMaskCharacterPresent) {
            commentAutoAbuseReportJpaRepository.delete(optionalAutoAbuseReportEntity.get());
            unmarkOrDeleteCommentDashboard(postUlid, path);
        }
    }

    private void savePostAutoAbuseReport(PostAutoAbuseReportEntity postAutoAbuseReportEntity,
                                         ProhibitedWordAnalysisResult analysisResult, LocalDateTime analyzedAt) {
        List<MatchedWordEntityRecord> matchedWords = getMatchedWordEntityRecords(analysisResult.matches());
        postAutoAbuseReportEntity.overwriteAnalysisFields(analysisResult.score(), matchedWords, analyzedAt);
        postAutoAbuseReportJpaRepository.save(postAutoAbuseReportEntity);
    }

    private void saveCommentAutoAbuseReport(CommentAutoAbuseReportEntity commentAutoAbuseReportEntity,
                                            ProhibitedWordAnalysisResult analysisResult, LocalDateTime analyzedAt) {
        List<MatchedWordEntityRecord> matchedWords = getMatchedWordEntityRecords(analysisResult.matches());
        commentAutoAbuseReportEntity.overwriteAnalysisFields(analysisResult.score(), matchedWords, analyzedAt);
        commentAutoAbuseReportJpaRepository.save(commentAutoAbuseReportEntity);
    }

    private void markPostDashboard(String postUlid, LocalDateTime analyzedAt) {
        PostAbuseReportDashboardEntity dashboardEntity = postAbuseReportDashboardJpaRepository.findById(postUlid)
                .orElseGet(() -> PostAbuseReportDashboardEntity.builder()
                        .post(postJpaRepository.findByUlid(postUlid)
                                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_POST, "post")))
                        .reportCount(0)
                        .build());
        dashboardEntity.markAsAutoDetected(analyzedAt);
        postAbuseReportDashboardJpaRepository.save(dashboardEntity);
    }

    private void markCommentDashboard(String postUlid, String path, LocalDateTime analyzedAt) {
        CommentAbuseReportDashboardEntity dashboardEntity = commentAbuseReportDashboardJpaRepository
                .findById(new CommentAbuseReportDashboardCompositeKey(postUlid, path))
                .orElseGet(() -> CommentAbuseReportDashboardEntity.builder()
                        .postUlid(postUlid)
                        .path(path)
                        .reportCount(0)
                        .build());
        dashboardEntity.markAsAutoDetected(analyzedAt);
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
