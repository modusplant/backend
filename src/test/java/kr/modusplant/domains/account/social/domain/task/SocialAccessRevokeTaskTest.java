package kr.modusplant.domains.account.social.domain.task;

import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.shared.exception.EmptyValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SocialAccessRevokeTaskTest {
    @Nested
    @DisplayName("create 테스트")
    class CreateTest {
        @Test
        @DisplayName("유효한 파라미터로 SocialAccessRevokeTask 반환")
        void testCreate_givenValidParameters_willReturnSocialAccessRevokeTask() {
            // given & when
            SocialAccessRevokeTask task = SocialAccessRevokeTask.create(
                    MEMBER_BASIC_USER_UUID, SocialProvider.KAKAO.getValue(), TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);

            // then
            assertThat(task.getAccountId()).isEqualTo(MEMBER_BASIC_USER_UUID);
            assertThat(task.getAuthProvider()).isEqualTo(SocialProvider.KAKAO.getValue());
            assertThat(task.getSocialAccessToken()).isEqualTo(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        }

        @Test
        @DisplayName("accountId가 null일 때 예외 반환")
        void testCreate_givenNullAccountId_willThrowException() {
            // given & when
            EmptyValueException emptyValueException = assertThrows(EmptyValueException.class, () ->
                    SocialAccessRevokeTask.create(null, SocialProvider.KAKAO.getValue(), TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN));

            // then
            assertThat(emptyValueException.getErrorCode()).isEqualTo(EMPTY_VALUE);
        }

        @Test
        @DisplayName("authProvider가 비어 있을 때 예외 반환")
        void testCreate_givenBlankAuthProvider_willThrowException() {
            // given & when
            EmptyValueException emptyValueException = assertThrows(EmptyValueException.class, () ->
                    SocialAccessRevokeTask.create(MEMBER_BASIC_USER_UUID, " ", TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN));

            // then
            assertThat(emptyValueException.getErrorCode()).isEqualTo(EMPTY_VALUE);
        }

        @Test
        @DisplayName("socialAccessToken이 null일 때 예외 반환")
        void testCreate_givenNullSocialAccessToken_willThrowException() {
            // given & when
            EmptyValueException emptyValueException = assertThrows(EmptyValueException.class, () ->
                    SocialAccessRevokeTask.create(MEMBER_BASIC_USER_UUID, SocialProvider.KAKAO.getValue(), null));

            // then
            assertThat(emptyValueException.getErrorCode()).isEqualTo(EMPTY_VALUE);
        }
    }

    @Test
    @DisplayName("소셜 액세스 토큰 원문을 담지 않은 문자열 반환")
    void testToString_givenTask_willReturnString() {
        // given
        SocialAccessRevokeTask task = SocialAccessRevokeTask.create(
                MEMBER_BASIC_USER_UUID, SocialProvider.KAKAO.getValue(), TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);

        // when
        String result = task.toString();

        // then
        assertThat(result)
                .contains(MEMBER_BASIC_USER_UUID.toString(), SocialProvider.KAKAO.getValue())
                .doesNotContain(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
    }
}
