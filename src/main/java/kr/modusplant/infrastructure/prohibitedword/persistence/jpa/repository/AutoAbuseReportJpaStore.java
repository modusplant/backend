package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoAbuseReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.record.MatchedWordEntityRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class AutoAbuseReportJpaStore {
    private final PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository;
    private final CommentAutoAbuseReportJpaRepository commentAutoAbuseReportJpaRepository;

    public boolean savePostAutoAbuseReport(String postUlid, ProhibitedWordAnalysisResult analysisResult) {
        LocalDateTime analyzedAt = analysisResult.analyzedAt();
        PostAutoAbuseReportEntity postAutoAbuseReportEntity = postAutoAbuseReportJpaRepository
                .findById(postUlid)
                .orElseGet(() -> PostAutoAbuseReportEntity.builder().postUlid(postUlid).build());
        if (postAutoAbuseReportEntity.getAnalyzedAt() != null && postAutoAbuseReportEntity.getAnalyzedAt().isAfter(analyzedAt)) {
            return false;
        }
        postAutoAbuseReportEntity.overwriteAnalysisFields(
                analysisResult.score(), getMatchedWordEntityRecords(analysisResult.matches()), analyzedAt);
        postAutoAbuseReportJpaRepository.save(postAutoAbuseReportEntity);
        return true;
    }

    public boolean deletePostAutoAbuseReport(String postUlid, LocalDateTime analyzedAt) {
        Optional<PostAutoAbuseReportEntity> optionalPostAutoAbuseReportEntity =
                postAutoAbuseReportJpaRepository.findById(postUlid);
        if (optionalPostAutoAbuseReportEntity.isEmpty()
                || optionalPostAutoAbuseReportEntity.get().getAnalyzedAt().isAfter(analyzedAt)) {
            return false;
        }
        postAutoAbuseReportJpaRepository.delete(optionalPostAutoAbuseReportEntity.get());
        return true;
    }

    public boolean saveCommentAutoAbuseReport(String postUlid, String path, ProhibitedWordAnalysisResult analysisResult) {
        LocalDateTime analyzedAt = analysisResult.analyzedAt();
        CommentAutoAbuseReportEntity commentAutoAbuseReportEntity = commentAutoAbuseReportJpaRepository
                .findById(new CommentAutoAbuseReportCompositeKey(postUlid, path))
                .orElseGet(() -> CommentAutoAbuseReportEntity.builder().postUlid(postUlid).path(path).build());
        if (commentAutoAbuseReportEntity.getAnalyzedAt() != null && commentAutoAbuseReportEntity.getAnalyzedAt().isAfter(analyzedAt)) {
            return false;
        }
        commentAutoAbuseReportEntity.overwriteAnalysisFields(
                analysisResult.score(), getMatchedWordEntityRecords(analysisResult.matches()), analyzedAt);
        commentAutoAbuseReportJpaRepository.save(commentAutoAbuseReportEntity);
        return true;
    }

    public boolean deleteCommentAutoAbuseReport(String postUlid, String path, LocalDateTime analyzedAt) {
        Optional<CommentAutoAbuseReportEntity> optionalCommentAutoAbuseReportEntity =
                commentAutoAbuseReportJpaRepository.findById(new CommentAutoAbuseReportCompositeKey(postUlid, path));
        if (optionalCommentAutoAbuseReportEntity.isEmpty()
                || optionalCommentAutoAbuseReportEntity.get().getAnalyzedAt().isAfter(analyzedAt)) {
            return false;
        }
        commentAutoAbuseReportJpaRepository.delete(optionalCommentAutoAbuseReportEntity.get());
        return true;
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
