package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.domains.member.common.util.usecase.model.read.PostAbuseReportDashboardReadModelTestUtils;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.member.usecase.model.read.PostAbuseReportDashboardReadModel;
import kr.modusplant.domains.post.domain.enums.PostDeletionType;
import kr.modusplant.shared.library.jackson.JacksonConfig;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import kr.modusplant.shared.enums.BooleanWithUnknown;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.jooq.JSONB;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_SIZE;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class PostAbuseReportDashboardJooqRepositoryTest implements PostAbuseReportDashboardReadModelTestUtils {
    private static final String ORDER_AND_LIMIT =
            " order by comm_post_abuse_report_dashboard.post_ulid desc fetch next ? rows only";
    private static final Object[] STATUS_VALUE_BINDINGS = {
            AbuseReportStatus.UNCHECKED.name(), AbuseReportStatus.UNCHECKED.getValue(),
            AbuseReportStatus.DISMISSED.name(), AbuseReportStatus.DISMISSED.getValue(),
            AbuseReportStatus.BLINDED.getValue()};

    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(JacksonConfig.objectMapper());

    @Test
    @DisplayName("상태와 마지막 게시글의 식별자로 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndPostUlid_givenStatusAndLastPostUlid_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        PostAbuseReportDashboardJooqRepository repository = createRepository(provider);

        // when
        List<PostAbuseReportDashboardReadModel> result = repository.getReadModelsByPageSizeAndStatusAndPostUlid(
                TEST_REPORT_SIZE, AbuseReportStatus.UNCHECKED.name(), TEST_POST_ULID);

        // then
        assertThat(result).isEqualTo(testPostAbuseReportDashboardReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).endsWith("from comm_post_abuse_report_dashboard "
                + "left outer join comm_post on comm_post_abuse_report_dashboard.post_ulid = comm_post.ulid "
                + "left outer join site_member on comm_post.auth_memb_uuid = site_member.uuid "
                + "where (comm_post_abuse_report_dashboard.post_ulid < ? "
                + "and comm_post_abuse_report_dashboard.status = ?)" + ORDER_AND_LIMIT);
        assertThat(statement.bindings()).startsWith(STATUS_VALUE_BINDINGS).endsWith(
                TEST_POST_ULID, AbuseReportStatus.UNCHECKED.name(), TEST_REPORT_SIZE + 1L);
    }

    @Test
    @DisplayName("상태와 마지막 게시글의 식별자 없이 조건 없는 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndPostUlid_givenNullStatusAndNullLastPostUlid_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        PostAbuseReportDashboardJooqRepository repository = createRepository(provider);

        // when
        List<PostAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndPostUlid(TEST_REPORT_SIZE, null, null);

        // then
        assertThat(result).isEqualTo(testPostAbuseReportDashboardReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).doesNotContain(" where ").endsWith(ORDER_AND_LIMIT);
        assertThat(statement.bindings()).hasSize(STATUS_VALUE_BINDINGS.length + 1).endsWith(TEST_REPORT_SIZE + 1L);
    }

    @Test
    @DisplayName("삭제된 게시글의 신고 조회 시 삭제 여부와 유형을 담은 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndPostUlid_givenDeletedPost_willReturnList() {
        // given
        PostAbuseReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createReadModelResult(true, false)));

        // when
        List<PostAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndPostUlid(TEST_REPORT_SIZE, null, null);

        // then
        assertThat(result).singleElement().satisfies(readModel -> {
            assertThat(readModel.isDeleted()).isEqualTo(BooleanWithUnknown.TRUE.getValue());
            assertThat(readModel.deletionType()).isEqualTo(PostDeletionType.SOFT);
        });
    }

    @Test
    @DisplayName("게시글이 없는 신고 조회 시 삭제 여부와 탈퇴 여부를 알 수 없는 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndPostUlid_givenReportWithoutPost_willReturnList() {
        // given
        PostAbuseReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createReadModelResult(null, null)));

        // when
        List<PostAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndPostUlid(TEST_REPORT_SIZE, null, null);

        // then
        assertThat(result).singleElement().satisfies(readModel -> {
            assertThat(readModel.isDeleted()).isEqualTo(BooleanWithUnknown.UNKNOWN.getValue());
            assertThat(readModel.deletionType()).isNull();
            assertThat(readModel.isWithdrawn()).isEqualTo(BooleanWithUnknown.UNKNOWN.getValue());
        });
    }

    @Test
    @DisplayName("탈퇴한 회원의 게시글에 대한 신고 조회 시 닉네임이 대체된 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndPostUlid_givenWithdrawnMember_willReturnList() {
        // given
        PostAbuseReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createReadModelResult(false, true)));

        // when
        List<PostAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndPostUlid(TEST_REPORT_SIZE, null, null);

        // then
        assertThat(result).singleElement().satisfies(readModel -> {
            assertThat(readModel.nickname()).isEqualTo(WITHDRAWN_MEMBER_DISPLAY_NICKNAME);
            assertThat(readModel.isWithdrawn()).isEqualTo(BooleanWithUnknown.TRUE.getValue());
        });
    }

    private PostAbuseReportDashboardJooqRepository createRepository(StatementRecordingDataProvider provider) {
        return new PostAbuseReportDashboardJooqRepository(provider.createDslContext());
    }

    private Result<?> createReadModelResult() {
        return createReadModelResult(false, false);
    }

    private Result<?> createReadModelResult(Boolean isPostDeletedSoftly, Boolean isWithdrawn) {
        PostAbuseReportDashboardReadModel readModel = testPostAbuseReportDashboardReadModel;
        return createResult(new Object[][]{{
                readModel.ulid(), readModel.title(), JSONB.valueOf(readModel.content().toString()), readModel.isPublished(),
                isPostDeletedSoftly, readModel.reportCount(), readModel.status(), readModel.statusValue(), readModel.firstReportedAt(),
                readModel.lastReportedAt(), readModel.isAutoDetected(), readModel.autoDetectedAt(),
                readModel.displayTimestamp(), readModel.nickname(), isWithdrawn}});
    }
}
