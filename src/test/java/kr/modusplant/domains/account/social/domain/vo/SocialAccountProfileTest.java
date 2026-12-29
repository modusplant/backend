package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.shared.exception.EmptyAccountIdException;
import kr.modusplant.domains.account.shared.exception.enums.AccountErrorCode;
import kr.modusplant.domains.account.social.common.util.domain.vo.SocialAccountProfileTestUtils;
import kr.modusplant.domains.account.social.domain.vo.nullobject.EmptySocialAccountId;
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

class SocialAccountProfileTest implements SocialAccountProfileTestUtils {
    @Test
    @DisplayName("전체 필드를 사용하여 SocialAccountProfile을 생성한다")
    void testCreate_givenAllFields_willReturnSocialAccountProfile() {
        // when
        SocialAccountProfile profile = SocialAccountProfile.create(
                testNormalMemberId,
                testBasicSocialCredentials,
                testNormalUserEmail,
                testNormalUserNickname,
                Role.USER
        );

        // then
        assertNotNull(profile);
        assertThat(profile.getAccountId()).isEqualTo(SocialAccountId.create(testNormalMemberId.getValue()));
        assertThat(profile.getSocialCredentials()).isEqualTo(testBasicSocialCredentials);
        assertThat(profile.getEmail()).isEqualTo(testNormalUserEmail);
        assertThat(profile.getNickname()).isEqualTo(testNormalUserNickname);
        assertThat(profile.getRole()).isEqualTo(Role.USER);
    }

    @Test
    @DisplayName("id 없이 새로운 계정 프로필 생성 시 빈 id를 지닌 SocialAccountProfile 반환")
    void testCreateNewAccount_givenFieldsWithoutId_willReturnSocialAccountProfileWithEmptyId() {
        // when
        SocialAccountProfile newProfile = SocialAccountProfile.createNewAccount(
                testKakaoSocialCredentials,
                testKakaoUserEmail,
                testKakaoUserNickname,
                Role.USER
        );

        // then
        assertNotNull(newProfile);
        assertThat(newProfile.getAccountId()).isSameAs(EmptySocialAccountId.create());
        assertThat(newProfile.getSocialCredentials()).isEqualTo(testKakaoSocialCredentials);
        assertThat(newProfile.getEmail()).isEqualTo(testKakaoUserEmail);
    }

    @Test
    @DisplayName("null인 계정 식별자로 SocialAccountProfile 생성 시 예외 반환")
    void testCreate_givenNullAccountId_willThrowException() {
        // when
        EmptyAccountIdException exception = assertThrows(EmptyAccountIdException.class,
                () -> SocialAccountProfile.create(
                        null, testKakaoSocialCredentials, testKakaoUserEmail, testKakaoUserNickname, Role.USER));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(AccountErrorCode.EMPTY_ACCOUNT_ID);
    }

    @ParameterizedTest
    @MethodSource("provideFieldsWithOneNull")
    @DisplayName("null인 필드로 SocialAccountProfile 생성 시 예외 반환")
    void testCreate_givenNullField_willThrowException(
            SocialCredentials socialCredentials, Email email, Nickname nickname, Role role, ErrorCode expectedErrorCode) {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> SocialAccountProfile.create(testKakaoAccountId, socialCredentials, email, nickname, role));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(expectedErrorCode);
    }

    @ParameterizedTest
    @MethodSource("provideFieldsWithOneNull")
    @DisplayName("null인 필드로 새로운 계정 프로필 생성 시 예외 반환")
    void testCreateNewAccount_givenNullField_willThrowException(
            SocialCredentials socialCredentials, Email email, Nickname nickname, Role role, ErrorCode expectedErrorCode) {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> SocialAccountProfile.createNewAccount(socialCredentials, email, nickname, role));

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
    @DisplayName("모든 필드 값이 같으면 두 객체는 동등하다")
    void useEqual_givenSameValues_willReturnTrue() {
        // given
        SocialAccountProfile sameProfile = SocialAccountProfile.create(
                testKakaoAccountId,
                testKakaoSocialCredentials,
                testKakaoUserEmail,
                testKakaoUserNickname,
                Role.USER
        );

        // when & then
        assertEquals(testKakaoSocialAccountProfile, sameProfile);
        assertEquals(testKakaoSocialAccountProfile.hashCode(), sameProfile.hashCode());
    }

    @Test
    @DisplayName("AccountId가 다르면 동등성 비교에서 false를 반환한다")
    void useEqual_givenDifferentAccountId_willReturnFalse() {
        // given
        SocialAccountProfile differentIdProfile = SocialAccountProfile.create(
                testGoogleAccountId, // ID만 다름
                testKakaoSocialCredentials,
                testKakaoUserEmail,
                testKakaoUserNickname,
                Role.USER
        );

        // when & then
        assertNotEquals(testKakaoSocialAccountProfile, differentIdProfile);
    }

    @Test
    @DisplayName("이메일 정보가 다른 프로필은 서로 다른 객체로 취급한다")
    void useEqual_givenDifferentEmail_willReturnFalse() {
        assertNotEquals(testKakaoSocialAccountProfile, testKakaoSocialAccountProfileWithBasicEmail);
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스와 비교 시 false를 반환한다")
    void useEqual_givenObjectOfDifferentClass_willReturnFalse() {
        assertNotEquals(testKakaoSocialAccountProfile, testKakaoAccountId);
    }

}