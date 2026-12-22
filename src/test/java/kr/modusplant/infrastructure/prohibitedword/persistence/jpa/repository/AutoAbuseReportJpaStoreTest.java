package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.CommentAbuseReportDashboardEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.PostAbuseReportDashboardEntityTestUtils;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.member.framework.outbound.jpa.compositekey.CommentAbuseReportDashboardCompositeKey;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.CommentAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.PostAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.CommentAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.PostAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.mapper.PrimaryCategoryJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.mapper.SecondaryCategoryJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.context.RepositoryOnlyContext;
import kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordAnalysisResultTestUtils;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoAbuseReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.record.MatchedWordEntityRecord;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.ReportConstant.*;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.library.jackson.JacksonConfig.objectMapper;
import static org.assertj.core.api.Assertions.assertThat;

@RepositoryOnlyContext
class AutoAbuseReportJpaStoreTest implements PostAbuseReportDashboardEntityTestUtils,
        CommentAbuseReportDashboardEntityTestUtils, ProhibitedWordAnalysisResultTestUtils {
    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(objectMapper());

    private final TestEntityManager entityManager;
    private final PrimaryCategoryJpaRepository primaryCategoryJpaRepository;
    private final SecondaryCategoryJpaRepository secondaryCategoryJpaRepository;
    private final PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository;
    private final AutoAbuseReportJpaStore autoAbuseReportJpaStore;

    @Autowired
    AutoAbuseReportJpaStoreTest(TestEntityManager entityManager,
                                PrimaryCategoryJpaRepository primaryCategoryJpaRepository,
                                SecondaryCategoryJpaRepository secondaryCategoryJpaRepository,
                                PostJpaRepository postJpaRepository,
                                PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository,
                                CommentAutoAbuseReportJpaRepository commentAutoAbuseReportJpaRepository,
                                PostAbuseReportDashboardJpaRepository postAbuseReportDashboardJpaRepository,
                                CommentAbuseReportDashboardJpaRepository commentAbuseReportDashboardJpaRepository) {
        this.entityManager = entityManager;
        this.primaryCategoryJpaRepository = primaryCategoryJpaRepository;
        this.secondaryCategoryJpaRepository = secondaryCategoryJpaRepository;
        this.postAutoAbuseReportJpaRepository = postAutoAbuseReportJpaRepository;
        this.autoAbuseReportJpaStore = new AutoAbuseReportJpaStore(
                postJpaRepository, postAutoAbuseReportJpaRepository, commentAutoAbuseReportJpaRepository,
                postAbuseReportDashboardJpaRepository, commentAbuseReportDashboardJpaRepository);
    }

    @Nested
    @DisplayName("게시글 자동 신고")
    class PostAutoAbuseReport {
        private String postUlid;
        private PostEntity postEntity;

        @BeforeEach
        void setUp() {
            MemberEntity memberEntity = entityManager.persist(createMemberBasicUserEntity());
            postEntity = entityManager.persist(
                    createPublishedPostEntityBuilder()
                            .primaryCategory(primaryCategoryJpaRepository.findById(1).orElseThrow())
                            .secondaryCategory(secondaryCategoryJpaRepository.findById(1).orElseThrow())
                            .authMember(memberEntity)
                            .build());
            postUlid = postEntity.getUlid();
            entityManager.flush();
            entityManager.clear();
        }

        @Test
        @DisplayName("대시보드가 없을 때 자동 신고 가능 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenReportableAndNoDashboard_willProcessAction() {
            // when
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            PostAutoAbuseReportEntity autoAbuseReport =findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
            PostAbuseReportDashboardEntity dashboard = findDashboard();
            assertThat(dashboard.getReportCount()).isZero();
            assertThat(dashboard.getStatus()).isEqualTo(AbuseReportStatus.UNCHECKED);
            assertThat(dashboard.getStatusChangedAt()).isNull();
            assertThat(dashboard.getFirstReportedAt()).isNull();
            assertThat(dashboard.getLastReportedAt()).isNull();
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("두 텍스트의 같은 위치 일치로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenSameOccurrenceInTwoTexts_willProcessAction() {
            // when
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResultWithSameOccurrenceInTwoTexts(TEST_REPORT_ANALYZED_AT));

            // then
            PostAutoAbuseReportEntity autoAbuseReport = findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(4);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(new MatchedWordEntityRecord("시발", 2));
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("신고된 대시보드가 있을 때 자동 신고 가능 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenReportableAndReportedDashboard_willProcessAction(AbuseReportStatus status) {
            // given
            persistReportedDashboard(status);

            // when
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNotNull();
            PostAbuseReportDashboardEntity dashboard = findDashboard();
            assertReportedFieldsUnchanged(dashboard, status);
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 나중의 자동 신고 가능 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenLaterReportable_willProcessAction() {
            // given
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            autoReportPostAbuse(postUlid, createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            PostAutoAbuseReportEntity autoAbuseReport =findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(4);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(new MatchedWordEntityRecord("dick", 2));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
            assertThat(findDashboard().getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 자동 신고 가능 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenEarlierReportable_willProcessAction() {
            // given
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            autoReportPostAbuse(postUlid, createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport().getScore()).isEqualTo(5);
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
            assertThat(findDashboard().getIsAutoDetected()).isTrue();
            assertThat(findDashboard().getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 자동 신고 청소 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenEarlierClean_willProcessAction() {
            // given
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            autoReportPostAbuse(postUlid, createCleanProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport().getScore()).isEqualTo(5);
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
            assertThat(findDashboard().getIsAutoDetected()).isTrue();
            assertThat(findDashboard().getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("자동 신고가 없을 때 자동 신고 청소 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenCleanAndNoAutoAbuseReport_willProcessAction() {
            // given
            persistReportedDashboard(AbuseReportStatus.UNCHECKED);

            // when
            autoReportPostAbuse(postUlid, createCleanProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNull();
            assertReportedFieldsUnchanged(findDashboard(), AbuseReportStatus.UNCHECKED);
            assertThat(findDashboard().getIsAutoDetected()).isFalse();
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("자동 신고 전용 행이 있을 때 자동 신고 청소 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenCleanAndAutoOnlyRow_willProcessAction(AbuseReportStatus status) {
            // given
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));
            changeStatus(status);

            // when
            autoReportPostAbuse(postUlid, createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNull();
            assertThat(findDashboard()).isNull();
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("신고된 대시보드가 있을 때 자동 신고 청소 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenCleanAndReportedDashboard_willProcessAction(AbuseReportStatus status) {
            // given
            persistReportedDashboard(status);
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            autoReportPostAbuse(postUlid, createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNull();
            PostAbuseReportDashboardEntity dashboard = findDashboard();
            assertReportedFieldsUnchanged(dashboard, status);
            assertThat(dashboard.getIsAutoDetected()).isFalse();
            assertThat(dashboard.getAutoDetectedAt()).isNull();
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("자동 신고 전용 행이 있을 때 마스크 문자가 남은 자동 신고 청소 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenCleanWithMaskCharacterAndAutoOnlyRow_willProcessAction(AbuseReportStatus status) {
            // given
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));
            changeStatus(status);
            int score = findAutoAbuseReport().getScore();

            // when
            autoReportPostAbuse(postUlid, createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT), true);

            // then
            assertThat(findAutoAbuseReport().getScore()).isEqualTo(score);
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
            PostAbuseReportDashboardEntity dashboard = findDashboard();
            assertThat(dashboard.getReportCount()).isZero();
            assertThat(dashboard.getStatus()).isEqualTo(status);
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("신고된 대시보드가 있을 때 마스크 문자가 남은 자동 신고 청소 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenCleanWithMaskCharacterAndReportedDashboard_willProcessAction(AbuseReportStatus status) {
            // given
            persistReportedDashboard(status);
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            autoReportPostAbuse(postUlid, createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT), true);

            // then
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
            PostAbuseReportDashboardEntity dashboard = findDashboard();
            assertReportedFieldsUnchanged(dashboard, status);
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("자동 신고가 없을 때 마스크 문자가 남은 자동 신고 청소 분석으로 autoReportPostAbuse 호출 시 활동 수행")
        void testAutoReportPostAbuse_givenCleanWithMaskCharacterAndNoAutoAbuseReport_willProcessAction() {
            // given & when
            autoReportPostAbuse(postUlid, createCleanProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT), true);

            // then
            assertThat(findAutoAbuseReport()).isNull();
            assertThat(findDashboard()).isNull();
        }

        @Test
        @DisplayName("자동 신고가 있을 때 deleteByPostUlid 호출 시 활동 수행")
        void testDeleteByPostUlid_givenAutoAbuseReport_willProcessAction() {
            // given
            autoReportPostAbuse(postUlid, createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            postAutoAbuseReportJpaRepository.deleteByPostUlid(postUlid);
            entityManager.flush();
            entityManager.clear();

            // then
            assertThat(findAutoAbuseReport()).isNull();
        }

        private void autoReportPostAbuse(String postUlid, ProhibitedWordAnalysisResult analysisResult) {
            autoReportPostAbuse(postUlid, analysisResult, false);
        }

        private void autoReportPostAbuse(String postUlid, ProhibitedWordAnalysisResult analysisResult, boolean isMaskCharacterPresent) {
            autoAbuseReportJpaStore.autoReportPostAbuse(postUlid, analysisResult, isMaskCharacterPresent);
            entityManager.flush();
            entityManager.clear();
        }

        private void persistReportedDashboard(AbuseReportStatus status) {
            entityManager.persist(createPostAbuseReportDashboardUncheckedEntityBuilder().post(entityManager.find(PostEntity.class, postEntity.getUlid()))
                    .reportCount(2).status(status).statusChangedAt(TEST_REPORT_CHECKED_AT).lastReportedAt(TEST_REPORT_CHECKED_AT).build());
            entityManager.flush();
            entityManager.clear();
        }

        private void changeStatus(AbuseReportStatus status) {
            PostAbuseReportDashboardEntity dashboard = findDashboard();
            switch (status) {
                case DISMISSED -> dashboard.dismiss();
                case BLINDED -> dashboard.approve();
                case UNCHECKED -> {
                }
            }
            entityManager.flush();
            entityManager.clear();
        }

        private void assertReportedFieldsUnchanged(PostAbuseReportDashboardEntity dashboard, AbuseReportStatus status) {
            assertThat(dashboard.getReportCount()).isEqualTo(2);
            assertThat(dashboard.getStatus()).isEqualTo(status);
            assertThat(dashboard.getStatusChangedAt()).isEqualTo(TEST_REPORT_CHECKED_AT);
            assertThat(dashboard.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
            assertThat(dashboard.getLastReportedAt()).isEqualTo(TEST_REPORT_CHECKED_AT);
        }

        private PostAutoAbuseReportEntity findAutoAbuseReport() {
            return entityManager.find(PostAutoAbuseReportEntity.class, postEntity.getUlid());
        }

        private PostAbuseReportDashboardEntity findDashboard() {
            return entityManager.find(PostAbuseReportDashboardEntity.class, postEntity.getUlid());
        }
    }

    @Nested
    @DisplayName("댓글 자동 신고")
    class CommentAutoAbuseReport {
        @Test
        @DisplayName("대시보드가 없을 때 자동 신고 가능 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenReportableAndNoDashboard_willProcessAction() {
            // when
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            CommentAutoAbuseReportEntity autoAbuseReport =findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(5);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(
                    new MatchedWordEntityRecord("시발", 2), new MatchedWordEntityRecord("바보", 1));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
            CommentAbuseReportDashboardEntity dashboard = findDashboard();
            assertThat(dashboard.getReportCount()).isZero();
            assertThat(dashboard.getStatus()).isEqualTo(AbuseReportStatus.UNCHECKED);
            assertThat(dashboard.getStatusChangedAt()).isNull();
            assertThat(dashboard.getFirstReportedAt()).isNull();
            assertThat(dashboard.getLastReportedAt()).isNull();
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("신고된 대시보드가 있을 때 자동 신고 가능 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenReportableAndReportedDashboard_willProcessAction(AbuseReportStatus status) {
            // given
            persistReportedDashboard(status);

            // when
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNotNull();
            CommentAbuseReportDashboardEntity dashboard = findDashboard();
            assertReportedFieldsUnchanged(dashboard, status);
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 나중의 자동 신고 가능 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenLaterReportable_willProcessAction() {
            // given
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            autoReportCommentAbuse(createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            CommentAutoAbuseReportEntity autoAbuseReport =findAutoAbuseReport();
            assertThat(autoAbuseReport.getScore()).isEqualTo(4);
            assertThat(autoAbuseReport.getMatchedWords()).containsExactly(new MatchedWordEntityRecord("dick", 2));
            assertThat(autoAbuseReport.getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
            assertThat(findDashboard().getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 자동 신고 가능 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenEarlierReportable_willProcessAction() {
            // given
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            autoReportCommentAbuse(createOtherReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport().getScore()).isEqualTo(5);
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
            assertThat(findDashboard().getIsAutoDetected()).isTrue();
            assertThat(findDashboard().getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("저장된 자동 신고보다 이전의 자동 신고 청소 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenEarlierClean_willProcessAction() {
            // given
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // when
            autoReportCommentAbuse(createCleanProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport().getScore()).isEqualTo(5);
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
            assertThat(findDashboard().getIsAutoDetected()).isTrue();
            assertThat(findDashboard().getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
        }

        @Test
        @DisplayName("자동 신고가 없을 때 자동 신고 청소 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenCleanAndNoAutoAbuseReport_willProcessAction() {
            // given
            persistReportedDashboard(AbuseReportStatus.UNCHECKED);

            // when
            autoReportCommentAbuse(createCleanProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNull();
            assertReportedFieldsUnchanged(findDashboard(), AbuseReportStatus.UNCHECKED);
            assertThat(findDashboard().getIsAutoDetected()).isFalse();
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("자동 신고 전용 행이 있을 때 자동 신고 청소 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenCleanAndAutoOnlyRow_willProcessAction(AbuseReportStatus status) {
            // given
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));
            changeStatus(status);

            // when
            autoReportCommentAbuse(createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNull();
            assertThat(findDashboard()).isNull();
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("신고된 대시보드가 있을 때 자동 신고 청소 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenCleanAndReportedDashboard_willProcessAction(AbuseReportStatus status) {
            // given
            persistReportedDashboard(status);
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            autoReportCommentAbuse(createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT));

            // then
            assertThat(findAutoAbuseReport()).isNull();
            CommentAbuseReportDashboardEntity dashboard = findDashboard();
            assertReportedFieldsUnchanged(dashboard, status);
            assertThat(dashboard.getIsAutoDetected()).isFalse();
            assertThat(dashboard.getAutoDetectedAt()).isNull();
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("자동 신고 전용 행이 있을 때 마스크 문자가 남은 자동 신고 청소 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenCleanWithMaskCharacterAndAutoOnlyRow_willProcessAction(AbuseReportStatus status) {
            // given
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));
            changeStatus(status);
            int score = findAutoAbuseReport().getScore();

            // when
            autoReportCommentAbuse(createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT), true);

            // then
            assertThat(findAutoAbuseReport().getScore()).isEqualTo(score);
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
            CommentAbuseReportDashboardEntity dashboard = findDashboard();
            assertThat(dashboard.getReportCount()).isZero();
            assertThat(dashboard.getStatus()).isEqualTo(status);
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @ParameterizedTest
        @EnumSource(AbuseReportStatus.class)
        @DisplayName("신고된 대시보드가 있을 때 마스크 문자가 남은 자동 신고 청소 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenCleanWithMaskCharacterAndReportedDashboard_willProcessAction(AbuseReportStatus status) {
            // given
            persistReportedDashboard(status);
            autoReportCommentAbuse(createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT));

            // when
            autoReportCommentAbuse(createCleanProhibitedWordAnalysisResult(TEST_REPORT_LATER_ANALYZED_AT), true);

            // then
            assertThat(findAutoAbuseReport().getAnalyzedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
            CommentAbuseReportDashboardEntity dashboard = findDashboard();
            assertReportedFieldsUnchanged(dashboard, status);
            assertThat(dashboard.getIsAutoDetected()).isTrue();
            assertThat(dashboard.getAutoDetectedAt()).isEqualTo(TEST_REPORT_ANALYZED_AT);
        }

        @Test
        @DisplayName("자동 신고가 없을 때 마스크 문자가 남은 자동 신고 청소 분석으로 autoReportCommentAbuse 호출 시 활동 수행")
        void testAutoReportCommentAbuse_givenCleanWithMaskCharacterAndNoAutoAbuseReport_willProcessAction() {
            // given & when
            autoReportCommentAbuse(createCleanProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT), true);

            // then
            assertThat(findAutoAbuseReport()).isNull();
            assertThat(findDashboard()).isNull();
        }

        private void autoReportCommentAbuse(ProhibitedWordAnalysisResult analysisResult) {
            autoReportCommentAbuse(analysisResult, false);
        }

        private void autoReportCommentAbuse(ProhibitedWordAnalysisResult analysisResult, boolean isMaskCharacterPresent) {
            autoAbuseReportJpaStore.autoReportCommentAbuse(TEST_POST_ULID, TEST_COMMENT_PATH, analysisResult, isMaskCharacterPresent);
            entityManager.flush();
            entityManager.clear();
        }

        private void persistReportedDashboard(AbuseReportStatus status) {
            entityManager.persist(createCommentAbuseReportDashboardUncheckedEntityBuilder()
                    .reportCount(2).status(status).statusChangedAt(TEST_REPORT_CHECKED_AT).lastReportedAt(TEST_REPORT_CHECKED_AT).build());
            entityManager.flush();
            entityManager.clear();
        }

        private void changeStatus(AbuseReportStatus status) {
            CommentAbuseReportDashboardEntity dashboard = findDashboard();
            switch (status) {
                case DISMISSED -> dashboard.dismiss();
                case BLINDED -> dashboard.approve();
                case UNCHECKED -> {
                }
            }
            entityManager.flush();
            entityManager.clear();
        }

        private void assertReportedFieldsUnchanged(CommentAbuseReportDashboardEntity dashboard, AbuseReportStatus status) {
            assertThat(dashboard.getReportCount()).isEqualTo(2);
            assertThat(dashboard.getStatus()).isEqualTo(status);
            assertThat(dashboard.getStatusChangedAt()).isEqualTo(TEST_REPORT_CHECKED_AT);
            assertThat(dashboard.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
            assertThat(dashboard.getLastReportedAt()).isEqualTo(TEST_REPORT_CHECKED_AT);
        }

        private CommentAutoAbuseReportEntity findAutoAbuseReport() {
            return entityManager.find(CommentAutoAbuseReportEntity.class, new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH));
        }

        private CommentAbuseReportDashboardEntity findDashboard() {
            return entityManager.find(CommentAbuseReportDashboardEntity.class, new CommentAbuseReportDashboardCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH));
        }
    }
}
