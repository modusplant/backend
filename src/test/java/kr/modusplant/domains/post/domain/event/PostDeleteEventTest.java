package kr.modusplant.domains.post.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostDeleteEventTest {
    @Nested
    @DisplayName("create 테스트")
    class CreateTest {
        @Test
        @DisplayName("유효한 파라미터로 PostDeleteEvent 반환")
        void testCreate_givenValidParameters_willReturnPostDeleteEvent() {
            // given & when
            PostDeleteEvent event = PostDeleteEvent.create(TEST_POST_ULID);

            // then
            assertThat(event.getPostUlid()).isEqualTo(TEST_POST_ULID);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = " ")
        @DisplayName("postUlid가 비었을 때 예외 반환")
        void testCreate_givenBlankPostUlid_willThrowException(String postUlid) {
            // given & when
            EmptyValueException exception =
                    assertThrows(EmptyValueException.class, () -> PostDeleteEvent.create(postUlid));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
        }
    }
}
