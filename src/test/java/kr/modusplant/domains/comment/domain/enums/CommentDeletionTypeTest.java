package kr.modusplant.domains.comment.domain.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class CommentDeletionTypeTest {

    @ParameterizedTest
    @CsvSource({
            "true, false, SOFT",
            "true, true, SOFT",
            "false, true, ABUSE_REPORT",
            "false, false, ",
            ", , "
    })
    @DisplayName("두 삭제 여부로 CommentDeletionType 반환")
    void testFrom_givenDeletionFlags_willReturnCommentDeletionType(
            Boolean isDeletedSoftly, Boolean isDeletedByAbuseReport, CommentDeletionType expectedDeletionType) {
        // when & then
        assertThat(CommentDeletionType.from(isDeletedSoftly, isDeletedByAbuseReport)).isEqualTo(expectedDeletionType);
    }
}
