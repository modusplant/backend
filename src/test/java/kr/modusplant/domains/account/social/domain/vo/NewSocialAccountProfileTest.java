package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.social.common.util.domain.vo.SocialAccountProfileTestUtils;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import kr.modusplant.shared.exception.supers.ErrorCode;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class NewSocialAccountProfileTest implements SocialAccountProfileTestUtils {
    private final NewSocialAccountProfile kakaoProfile = NewSocialAccountProfile.create(
            testKakaoSocialCredentials, testKakaoUserEmail, testKakaoUserNickname, Role.USER);

    @Test
    @DisplayName("전체 필드를 사용하여 NewSocialAccountProfile을 생성한다")
    void testCreate_givenAllFields_willReturnNewSocialAccountProfile() {
        // when
        NewSocialAccountProfile profile = NewSocialAccountProfile.create(
                testKakaoSocialCredentials, testKakaoUserEmail, testKakaoUserNickname, Role.USER);

        // then
        assertThat(profile.getSocialCredentials()).isEqualTo(testKakaoSocialCredentials);
        assertThat(profile.getEmail()).isEqualTo(testKakaoUserEmail);
        assertThat(profile.getNickname()).isEqualTo(testKakaoUserNickname);
        assertThat(profile.getRole()).isEqualTo(Role.USER);
    }

    @ParameterizedTest
    @MethodSource("provideFieldsWithOneNull")
    @DisplayName("null인 필드로 NewSocialAccountProfile 생성 시 예외 반환")
    void testCreate_givenNullField_willThrowException(
            SocialCredentials socialCredentials, Email email, Nickname nickname, Role role, ErrorCode expectedErrorCode) {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> NewSocialAccountProfile.create(socialCredentials, email, nickname, role));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(expectedErrorCode);
    }

    private static Stream<Arguments> provideFieldsWithOneNull() {
        return Stream.of(
                Arguments.of(null, testKakaoUserEmail, testKakaoUserNickname, Role.USER, GeneralErrorCode.EMPTY_VALUE),
                Arguments.of(testKakaoSocialCredentials, null, testKakaoUserNickname, Role.USER, KernelErrorCode.EMPTY_EMAIL),
                Arguments.of(testKakaoSocialCredentials, testKakaoUserEmail, null, Role.USER, KernelErrorCode.EMPTY_NICKNAME),
                Arguments.of(testKakaoSocialCredentials, testKakaoUserEmail, testKakaoUserNickname, null, GeneralErrorCode.EMPTY_VALUE)
        );
    }

    @Test
    @DisplayName("같은 인스턴스는 동등하다")
    void useEqual_givenSameInstance_willReturnTrue() {
        assertEquals(kakaoProfile, kakaoProfile);
    }

    @Test
    @DisplayName("모든 필드 값이 같으면 두 객체는 동등하다")
    void useEqual_givenSameValues_willReturnTrue() {
        // given
        NewSocialAccountProfile sameProfile = NewSocialAccountProfile.create(
                testKakaoSocialCredentials, testKakaoUserEmail, testKakaoUserNickname, Role.USER);

        // when & then
        assertEquals(kakaoProfile, sameProfile);
        assertEquals(kakaoProfile.hashCode(), sameProfile.hashCode());
    }

    @Test
    @DisplayName("이메일이 다르면 동등성 비교에서 false를 반환한다")
    void useEqual_givenDifferentEmail_willReturnFalse() {
        // given
        NewSocialAccountProfile differentEmailProfile = NewSocialAccountProfile.create(
                testKakaoSocialCredentials, testNormalUserEmail, testKakaoUserNickname, Role.USER);

        // when & then
        assertNotEquals(kakaoProfile, differentEmailProfile);
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스와 비교 시 false를 반환한다")
    void useEqual_givenObjectOfDifferentClass_willReturnFalse() {
        assertNotEquals(testKakaoSocialAccountProfile, kakaoProfile);
    }
}
