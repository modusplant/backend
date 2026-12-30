package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PrimaryCategoryJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.SecondaryCategoryJpaRepository;
import kr.modusplant.infrastructure.context.RepositoryOnlyContext;
import kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordAnalysisResultTestUtils;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoAbuseReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.record.MatchedWordEntityRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDateTime;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_ANALYZED_AT;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_LATER_ANALYZED_AT;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.Assertions.assertThat;

@RepositoryOnlyContext
class AutoAbuseReportJpaStoreTest implements PostEntityTestUtils, ProhibitedWordAnalysisResultTestUtils {
    private final TestEntityManager entityManager;
    private final PrimaryCategoryJpaRepository primaryCategoryJpaRepository;
    private final SecondaryCategoryJpaRepository secondaryCategoryJpaRepository;
    private final PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository;
    private final AutoAbuseReportJpaStore autoAbuseReportJpaStore;

    @Autowired
    AutoAbuseReportJpaStoreTest(TestEntityManager entityManager,
                                PrimaryCategoryJpaRepository primaryCategoryJpaRepository,
                                SecondaryCategoryJpaRepository secondaryCategoryJpaRepository,
                                PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository,
                                CommentAutoAbuseReportJpaRepository commentAutoAbuseReportJpaRepository) {
        this.entityManager = entityManager;
        this.primaryCategoryJpaRepository = primaryCategoryJpaRepository;
        this.secondaryCategoryJpaRepository = secondaryCategoryJpaRepository;
        this.postAutoAbuseReportJpaRepository = postAutoAbuseReportJpaRepository;
        this.autoAbuseReportJpaStore = new AutoAbuseReportJpaStore(
                postAutoAbuseReportJpaRepository, commentAutoAbuseReportJpaRepository);
    }

    @Nested
    @DisplayName("게시글 자동 신고")
    class PostAutoAbuseReport {
        private String postUlid;

        @BeforeEach
        void setUp() {
            MemberEntity memberEntity = entityManager.persist(createMemberBasicUserEntity());
            postUlid = entityManager.persist(
                    createPublishedPostEntityBuilder()
                            .primaryCategory(primaryCategoryJpaRepository.findById(1).orElseThrow())
                            .secondaryCategory(secondaryCategoryJpaRepository.findById(1).orElseThrow())
                            .authMember(memberEntity)
                            .build()).getUlid();
            entityManager.flush();
            entityManager.clear();
        }

        @Test
        @DisplayName("저장된 자동 신고가 없을 때 savePostAutoAbuseReport 호출 시 true 반환")
        void testSavePostAutoAbuseReport_givenNoAutoAbuseReport_willReturnTrue() {
            // when
            boolean isChanged = savePostAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(isChanged).isTrue();
            PostAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("두 텍스트의 같은 위치 일치로 savePostAutoAbuseReport 호출 시 true 반환")
        void testSavePostAutoAbuseReport_givenSameOccurrenceInTwoTexts_willReturnTrue() {
            // when
            boolean isChanged = savePostAutoAbuseReport(
                    createReportableProhibitedWordAnalysisResultWithSameOccurrenceInTwoTexts(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(isChanged).isTrue();
            PostAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(4);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(new MatchedWordEntityRecord("시발", 2));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 나중의 분석으로 savePostAutoAbuseReport 호출 시 true 반환")
        void testSavePostAutoAbuseReport_givenLaterAnalysis_willReturnTrue() {
            // given
            savePostAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            boolean isChanged = savePostAutoAbuseReport(createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            assertThat(isChanged).isTrue();
            PostAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(4);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(new MatchedWordEntityRecord("dick", 2));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 분석으로 savePostAutoAbuseReport 호출 시 false 반환")
        void testSavePostAutoAbuseReport_givenEarlierAnalysis_willReturnFalse() {
            // given
            savePostAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            boolean isChanged = savePostAutoAbuseReport(createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(isChanged).isFalse();
            PostAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 나중의 분석 시점으로 deletePostAutoAbuseReport 호출 시 true 반환")
        void testDeletePostAutoAbuseReport_givenLaterAnalysis_willReturnTrue() {
            // given
            savePostAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            boolean isChanged = deletePostAutoAbuseReport(TEST_REPORT_LATER_ANALYZED_AT);

            // then
            assertThat(isChanged).isTrue();
            assertThat(findAutoAbuseReport()).isNull();
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 분석 시점으로 deletePostAutoAbuseReport 호출 시 false 반환")
        void testDeletePostAutoAbuseReport_givenEarlierAnalysis_willReturnFalse() {
            // given
            savePostAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            boolean isChanged = deletePostAutoAbuseReport(TEST_REPORT_ANALYZED_AT);

            // then
            assertThat(isChanged).isFalse();
            PostAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고가 없을 때 deletePostAutoAbuseReport 호출 시 false 반환")
        void testDeletePostAutoAbuseReport_givenNoAutoAbuseReport_willReturnFalse() {
            // when
            boolean isChanged = deletePostAutoAbuseReport(TEST_REPORT_ANALYZED_AT);

            // then
            assertThat(isChanged).isFalse();
            assertThat(findAutoAbuseReport()).isNull();
        }

        @Test
        @DisplayName("자동 신고가 있을 때 deleteByPostUlid 호출 시 활동 수행")
        void testDeleteByPostUlid_givenAutoAbuseReport_willProcessAction() {
            // given
            savePostAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            postAutoAbuseReportJpaRepository.deleteByPostUlid(postUlid);
            entityManager.flush();
            entityManager.clear();

            // then
            assertThat(findAutoAbuseReport()).isNull();
        }

        private boolean savePostAutoAbuseReport(ProhibitedWordAnalysisResult analysisResult) {
            boolean isChanged = autoAbuseReportJpaStore.savePostAutoAbuseReport(postUlid, analysisResult);
            entityManager.flush();
            entityManager.clear();
            return isChanged;
        }

        private boolean deletePostAutoAbuseReport(LocalDateTime analyzedAt) {
            boolean isChanged = autoAbuseReportJpaStore.deletePostAutoAbuseReport(postUlid, analyzedAt);
            entityManager.flush();
            entityManager.clear();
            return isChanged;
        }

        private PostAutoAbuseReportEntity findAutoAbuseReport() {
            return entityManager.find(PostAutoAbuseReportEntity.class, postUlid);
        }
    }

    @Nested
    @DisplayName("댓글 자동 신고")
    class CommentAutoAbuseReport {
        @Test
        @DisplayName("저장된 자동 신고가 없을 때 saveCommentAutoAbuseReport 호출 시 true 반환")
        void testSaveCommentAutoAbuseReport_givenNoAutoAbuseReport_willReturnTrue() {
            // when
            boolean isChanged = saveCommentAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(isChanged).isTrue();
            CommentAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 나중의 분석으로 saveCommentAutoAbuseReport 호출 시 true 반환")
        void testSaveCommentAutoAbuseReport_givenLaterAnalysis_willReturnTrue() {
            // given
            saveCommentAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            boolean isChanged = saveCommentAutoAbuseReport(createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            assertThat(isChanged).isTrue();
            CommentAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(4);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(new MatchedWordEntityRecord("dick", 2));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 분석으로 saveCommentAutoAbuseReport 호출 시 false 반환")
        void testSaveCommentAutoAbuseReport_givenEarlierAnalysis_willReturnFalse() {
            // given
            saveCommentAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            boolean isChanged = saveCommentAutoAbuseReport(createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(isChanged).isFalse();
            CommentAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 나중의 분석 시점으로 deleteCommentAutoAbuseReport 호출 시 true 반환")
        void testDeleteCommentAutoAbuseReport_givenLaterAnalysis_willReturnTrue() {
            // given
            saveCommentAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            boolean isChanged = deleteCommentAutoAbuseReport(TEST_REPORT_LATER_ANALYZED_AT);

            // then
            assertThat(isChanged).isTrue();
            assertThat(findAutoAbuseReport()).isNull();
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 분석 시점으로 deleteCommentAutoAbuseReport 호출 시 false 반환")
        void testDeleteCommentAutoAbuseReport_givenEarlierAnalysis_willReturnFalse() {
            // given
            saveCommentAutoAbuseReport(createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            boolean isChanged = deleteCommentAutoAbuseReport(TEST_REPORT_ANALYZED_AT);

            // then
            assertThat(isChanged).isFalse();
            CommentAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고가 없을 때 deleteCommentAutoAbuseReport 호출 시 false 반환")
        void testDeleteCommentAutoAbuseReport_givenNoAutoAbuseReport_willReturnFalse() {
            // when
            boolean isChanged = deleteCommentAutoAbuseReport(TEST_REPORT_ANALYZED_AT);

            // then
            assertThat(isChanged).isFalse();
            assertThat(findAutoAbuseReport()).isNull();
        }

        private boolean saveCommentAutoAbuseReport(ProhibitedWordAnalysisResult analysisResult) {
            boolean isChanged = autoAbuseReportJpaStore.saveCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, analysisResult);
            entityManager.flush();
            entityManager.clear();
            return isChanged;
        }

        private boolean deleteCommentAutoAbuseReport(LocalDateTime analyzedAt) {
            boolean isChanged = autoAbuseReportJpaStore.deleteCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, analyzedAt);
            entityManager.flush();
            entityManager.clear();
            return isChanged;
        }

        private CommentAutoAbuseReportEntity findAutoAbuseReport() {
            return entityManager.find(CommentAutoAbuseReportEntity.class, new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH));
        }
    }
}
