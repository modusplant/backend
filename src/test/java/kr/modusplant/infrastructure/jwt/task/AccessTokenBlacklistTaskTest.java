package kr.modusplant.infrastructure.jwt.task;

import kr.modusplant.shared.exception.EmptyValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccessTokenBlacklistTaskTest {
    @Nested
    @DisplayName("create 테스트")
    class CreateTest {
        @Test
        @DisplayName("유효한 접근 토큰으로 AccessTokenBlacklistTask 반환")
        void testCreate_givenValidAccessToken_willReturnAccessTokenBlacklistTask() {
            // given & when
            AccessTokenBlacklistTask task = AccessTokenBlacklistTask.create(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN);

            // then
            assertThat(task.getAccessToken()).isEqualTo(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN);
        }

        @Test
        @DisplayName("accessToken이 null일 때 예외 반환")
        void testCreate_givenNullAccessToken_willThrowException() {
            // given & when
            EmptyValueException emptyValueException = assertThrows(EmptyValueException.class, () ->
                    AccessTokenBlacklistTask.create(null));

            // then
            assertThat(emptyValueException.getErrorCode()).isEqualTo(EMPTY_VALUE);
        }
    }
}
