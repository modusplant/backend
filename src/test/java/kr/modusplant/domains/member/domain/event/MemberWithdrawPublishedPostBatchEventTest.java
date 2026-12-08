package kr.modusplant.domains.member.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemberWithdrawPublishedPostBatchEventTest {
    @Nested
    @DisplayName("create 테스트")
    class CreateTest {
        @Test
        @DisplayName("유효한 파라미터로 MemberWithdrawPublishedPostBatchEvent 반환")
        void testCreate_givenValidParameters_willReturnMemberWithdrawPublishedPostBatchEvent() {
            // given & when
            MemberWithdrawPublishedPostBatchEvent event =
                    MemberWithdrawPublishedPostBatchEvent.create(TEST_POST_ULID_ARRAY);

            // then
            assertThat(event.getPublishedPostUlids()).isEqualTo(TEST_POST_ULID_ARRAY);
        }

        @Test
        @DisplayName("publishedPostUlids가 null일 때 예외 반환")
        void testCreate_givenNullPublishedPostUlids_willThrowException() {
            // given & when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                    MemberWithdrawPublishedPostBatchEvent.create(null));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
        }

        @Test
        @DisplayName("publishedPostUlids가 비어 있을 때 예외 반환")
        void testCreate_givenEmptyPublishedPostUlids_willThrowException() {
            // given & when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                    MemberWithdrawPublishedPostBatchEvent.create(new String[]{}));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
        }
    }
}
