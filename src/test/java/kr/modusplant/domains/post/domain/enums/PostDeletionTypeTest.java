package kr.modusplant.domains.post.domain.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PostDeletionTypeTest {
    @Test
    @DisplayName("소프트 삭제된 게시글로 PostDeletionType 반환")
    void testFrom_givenTrue_willReturnPostDeletionType() {
        // given & when & then
        assertThat(PostDeletionType.from(true)).isEqualTo(PostDeletionType.SOFT);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(booleans = false)
    @DisplayName("삭제되지 않았거나 삭제 여부를 알 수 없는 게시글로 null 반환")
    void testFrom_givenFalseOrNull_willReturnNull(Boolean isDeletedSoftly) {
        // given & when & then
        assertThat(PostDeletionType.from(isDeletedSoftly)).isNull();
    }
}
