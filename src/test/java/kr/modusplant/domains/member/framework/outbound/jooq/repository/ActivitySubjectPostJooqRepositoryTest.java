package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static org.assertj.core.api.Assertions.assertThat;

class ActivitySubjectPostJooqRepositoryTest {
    private static final String POST_ULID_ARRAY_BINDING = "{\"" + TEST_POST_ULID + "\"}";

    private final StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
    private final ActivitySubjectPostJooqRepository repository =
            new ActivitySubjectPostJooqRepository(provider.createDslContext());

    @Test
    @DisplayName("게시글의 식별자 배열로 연관된 레코드 삭제 활동 수행")
    void testDeleteRelatedRecordsByPostUlids_givenPostUlids_willDeleteRelatedRecords() {
        // when
        repository.deleteRelatedRecordsByPostUlids(TEST_POST_ULID_ARRAY);

        // then
        List<String> expectedStatements = Stream.of("comm_post_like", "comm_post_bookmark", "comm_post_abu_rep",
                        "comm_post_abuse_report_dashboard", "comm_post_auto_abu_rep")
                .map(table -> "delete from %1$s where %1$s.post_ulid = any (cast('%2$s' as varchar[]))"
                        .formatted(table, POST_ULID_ARRAY_BINDING))
                .toList();
        assertThat(provider.getRecordedStatements()).extracting(RecordedStatement::sql)
                .containsExactlyElementsOf(expectedStatements);
    }

    @Test
    @DisplayName("게시글의 식별자 배열로 게시글 삭제 활동 수행")
    void testDeleteAllByPostUlids_givenPostUlids_willDeletePosts() {
        // when
        repository.deleteAllByPostUlids(TEST_POST_ULID_ARRAY);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .isEqualTo("delete from comm_post where comm_post.ulid = any (cast(? as varchar[]))");
        assertThat(statement.bindings()).containsExactly(POST_ULID_ARRAY_BINDING);
    }
}
