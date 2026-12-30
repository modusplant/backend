package kr.modusplant.domains.account.social.domain.entity;

import kr.modusplant.domains.account.social.common.util.domain.entity.SocialProfileTestUtils;
import kr.modusplant.domains.account.social.domain.exception.EmptyValueException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.domain.vo.SocialCredentials;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.shared.exception.InvalidValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_KAKAO_USER_PROVIDER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class SocialProfileTest implements SocialProfileTestUtils {
    @Test
    @DisplayName("유효한 정보들로 SocialProfile을 생성한다")
    void testCreate_givenValidInfo_willReturnSocialProfile() {
        // when
        SocialProfile profile = SocialProfile.create(
                SocialProvider.KAKAO,
                MEMBER_AUTH_KAKAO_USER_PROVIDER_ID,
                testKakaoUserEmail,
                testKakaoSocialNickname
        );

        // then
        assertNotNull(profile);
        assertThat(profile.getSocialCredentials()).isEqualTo(SocialCredentials.createKakao(MEMBER_AUTH_KAKAO_USER_PROVIDER_ID));
        assertThat(profile.getEmail()).isEqualTo(testKakaoUserEmail);
        assertThat(profile.getSocialNickname()).isEqualTo(testKakaoSocialNickname);
    }

    @Test
    @DisplayName("null인 제공자로 SocialProfile 생성 시 예외 반환")
    void testCreate_givenNullProvider_willThrowException() {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () -> SocialProfile.create(
                null, MEMBER_AUTH_KAKAO_USER_PROVIDER_ID, testKakaoUserEmail, testKakaoSocialNickname));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SocialIdentityErrorCode.EMPTY_PROVIDER);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("비어 있는 제공자 id로 SocialProfile 생성 시 예외 반환")
    void testCreate_givenBlankProviderId_willThrowException(String providerId) {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () -> SocialProfile.create(
                SocialProvider.KAKAO, providerId, testKakaoUserEmail, testKakaoSocialNickname));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SocialIdentityErrorCode.EMPTY_PROVIDER_ID);
    }

    @ParameterizedTest
    @CsvSource({"KAKAO, 9", "KAKAO, 19", "GOOGLE, 20", "GOOGLE, 255"})
    @DisplayName("최대 길이 이하인 제공자 id로 생성 시 SocialProfile 반환")
    void testCreate_givenProviderIdWithinMaxLength_willReturnSocialProfile(SocialProvider socialProvider, int providerIdLength) {
        // given
        String providerId = "1".repeat(providerIdLength);

        // when
        SocialProfile profile = SocialProfile.create(socialProvider, providerId, testKakaoUserEmail, testKakaoSocialNickname);

        // then
        assertThat(profile.getSocialCredentials().getProviderId()).isEqualTo(providerId);
    }

    @ParameterizedTest
    @CsvSource({"KAKAO, 20", "GOOGLE, 256"})
    @DisplayName("최대 길이를 초과한 제공자 id로 SocialProfile 생성 시 예외 반환")
    void testCreate_givenProviderIdOverMaxLength_willThrowException(SocialProvider socialProvider, int providerIdLength) {
        // given
        String providerId = "1".repeat(providerIdLength);

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class, () -> SocialProfile.create(
                socialProvider, providerId, testKakaoUserEmail, testKakaoSocialNickname));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SocialIdentityErrorCode.INVALID_PROVIDER_ID);
    }

    @Test
    @DisplayName("같은 값을 가진 두 SocialProfile 객체는 동등하다")
    void useEqual_givenSameValues_willReturnTrue() {
        // given
        SocialProfile firstProfile = SocialProfile.create(
                SocialProvider.GOOGLE,
                MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID,
                testGoogleUserEmail,
                testGoogleSocialNickname
        );

        // when & then
        assertEquals(testGoogleSocialProfile, firstProfile);
        assertEquals(firstProfile.hashCode(), testGoogleSocialProfile.hashCode());
    }

    @Test
    @DisplayName("소셜 계정이 같고 이메일과 닉네임이 다른 인스턴스에 대한 equals 호출은 true를 반환한다")
    void useEqual_givenSameSocialCredentialsAndDifferentEmailAndNickname_willReturnTrue() {
        assertEquals(testKakaoSocialProfile, testKakaoSocialProfileWithBasicEmail);
        assertEquals(testKakaoSocialProfile.hashCode(), testKakaoSocialProfileWithBasicEmail.hashCode());
    }

    @Test
    @DisplayName("소셜 계정이 다르고 이메일과 닉네임이 같은 인스턴스에 대한 equals 호출은 false를 반환한다")
    void useEqual_givenDifferentSocialCredentials_willReturnFalse() {
        assertNotEquals(testKakaoSocialProfileWithBasicEmail, testGoogleSocialProfileWithBasicEmail);
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스에 대한 equals 호출은 false를 반환한다")
    void useEqual_givenObjectOfDifferentClass_willReturnFalse() {
        assertNotEquals(testKakaoSocialProfile, testKakaoUserEmail);
    }

    @Test
    @DisplayName("null과 비교 시 false를 반환한다")
    void useEqual_givenNull_willReturnFalse() {
        assertNotEquals(null, testKakaoSocialProfile);
    }

}