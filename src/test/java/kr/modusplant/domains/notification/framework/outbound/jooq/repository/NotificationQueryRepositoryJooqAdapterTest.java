package kr.modusplant.domains.notification.framework.outbound.jooq.repository;

import kr.modusplant.domains.notification.common.util.usecase.record.NotificationReadModelTestUtils;
import kr.modusplant.domains.notification.domain.enums.NotificationStatusType;
import kr.modusplant.domains.notification.framework.outbound.jooq.mapper.NotificationJooqMapperImpl;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;

import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_RECIPIENT_ID;
import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_ULID;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class NotificationQueryRepositoryJooqAdapterTest implements NotificationReadModelTestUtils {
    private static final int SIZE = 2;
    private static final String ORDER_AND_LIMIT =
            " order by comm_notification.created_at desc, comm_notification.ulid desc fetch next ? rows only";

    @Test
    @DisplayName("상태와 커서 없이 수신자의 알림 List 반환")
    void testFindByStatusWithCursor_givenNullStatusAndNullCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult(
                TEST_COMMENT_ADDED_UNREAD_NOTIFICATION_READ_MODEL, TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL));
        NotificationQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<NotificationReadModel> result =
                repository.findByStatusWithCursor(null, TEST_NOTIFICATION_RECIPIENT_ID, null, SIZE);

        // then
        assertThat(result).containsExactly(
                TEST_COMMENT_ADDED_UNREAD_NOTIFICATION_READ_MODEL, TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .endsWith("from comm_notification left outer join site_member on comm_notification.actor_id = site_member.uuid "
                        + "where comm_notification.recipient_id = cast(? as uuid)" + ORDER_AND_LIMIT);
        assertThat(statement.bindings()).containsExactly(TEST_NOTIFICATION_RECIPIENT_ID, SIZE + 1L);
    }

    @Test
    @DisplayName("읽지 않은 상태로 수신자의 알림 List 반환")
    void testFindByStatusWithCursor_givenUnreadStatus_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createReadModelResult(TEST_COMMENT_ADDED_UNREAD_NOTIFICATION_READ_MODEL));
        NotificationQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<NotificationReadModel> result = repository.findByStatusWithCursor(
                NotificationStatusType.UNREAD, TEST_NOTIFICATION_RECIPIENT_ID, null, SIZE);

        // then
        assertThat(result).containsExactly(TEST_COMMENT_ADDED_UNREAD_NOTIFICATION_READ_MODEL);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).endsWith("where (comm_notification.recipient_id = cast(? as uuid) "
                + "and comm_notification.status = ?)" + ORDER_AND_LIMIT);
        assertThat(statement.bindings())
                .containsExactly(TEST_NOTIFICATION_RECIPIENT_ID, NotificationStatusType.UNREAD.name(), SIZE + 1L);
    }

    @Test
    @DisplayName("커서로 커서 이후의 알림 List 반환")
    void testFindByStatusWithCursor_givenCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createResult(new Object[][]{{testDate}}),
                createReadModelResult(TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL));
        NotificationQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<NotificationReadModel> result = repository.findByStatusWithCursor(
                null, TEST_NOTIFICATION_RECIPIENT_ID, TEST_NOTIFICATION_ULID, SIZE);

        // then
        assertThat(result).containsExactly(TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL);
        List<RecordedStatement> statements = provider.getRecordedStatements();
        assertThat(statements).hasSize(2);
        assertThat(statements.getFirst().sql()).isEqualTo(
                "select comm_notification.created_at from comm_notification where comm_notification.ulid = ?");
        assertThat(statements.getFirst().bindings()).containsExactly(TEST_NOTIFICATION_ULID);
        assertThat(statements.getLast().sql()).endsWith("where (comm_notification.recipient_id = cast(? as uuid) "
                + "and (comm_notification.created_at, comm_notification.ulid) < (cast(? as timestamp(6)), ?))"
                + ORDER_AND_LIMIT);
        assertThat(statements.getLast().bindings()).containsExactly(
                TEST_NOTIFICATION_RECIPIENT_ID, Timestamp.valueOf(testDate), TEST_NOTIFICATION_ULID, SIZE + 1L);
    }

    @Test
    @DisplayName("공백 커서로 커서 조건 없는 알림 List 반환")
    void testFindByStatusWithCursor_givenBlankCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult());
        NotificationQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<NotificationReadModel> result =
                repository.findByStatusWithCursor(null, TEST_NOTIFICATION_RECIPIENT_ID, " ", SIZE);

        // then
        assertThat(result).isEmpty();
        assertThat(provider.getOnlyRecordedStatement().bindings())
                .containsExactly(TEST_NOTIFICATION_RECIPIENT_ID, SIZE + 1L);
    }

    private NotificationQueryRepositoryJooqAdapter createRepository(StatementRecordingDataProvider provider) {
        return new NotificationQueryRepositoryJooqAdapter(provider.createDslContext(), new NotificationJooqMapperImpl());
    }

    private Result<?> createReadModelResult(NotificationReadModel... readModels) {
        return createResult(Arrays.stream(readModels)
                .map(readModel -> new Object[]{
                        readModel.ulid(), readModel.recipientId(), readModel.actorId(), readModel.actorNickname(),
                        readModel.actorIsWithdrawn(), readModel.action().name(), readModel.status().name(), readModel.postUlid(),
                        readModel.commentPath(), readModel.contentPreview(), readModel.createdAt()})
                .toArray(Object[][]::new));
    }
}
