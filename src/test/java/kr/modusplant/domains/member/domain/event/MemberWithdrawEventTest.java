package kr.modusplant.domains.member.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemberWithdrawEventTest {
    @Nested
    @DisplayName("create 테스트")
    class CreateTest {
        @Test
        @DisplayName("유효한 파라미터로 MemberWithdrawEvent 반환")
        void testCreate_givenValidParameters_willReturnMemberWithdrawEvent() {
            // given & when
            MemberWithdrawEvent event = MemberWithdrawEvent.create(MEMBER_BASIC_USER_UUID);

            // then
            assertThat(event.getMemberId()).isEqualTo(MEMBER_BASIC_USER_UUID);
        }

        @Test
        @DisplayName("memberId가 null일 때 예외 반환")
        void testCreate_givenNullMemberId_willThrowException() {
            // given & when
            EmptyValueException exception =
                    assertThrows(EmptyValueException.class, () -> MemberWithdrawEvent.create(null));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
        }
    }
}
