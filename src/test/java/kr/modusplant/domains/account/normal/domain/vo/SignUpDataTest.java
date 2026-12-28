package kr.modusplant.domains.account.normal.domain.vo;

import kr.modusplant.domains.account.normal.common.util.domain.vo.AgreedTermVersionTestUtils;
import kr.modusplant.domains.account.normal.common.util.domain.vo.SignUpDataTestUtils;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.kernel.common.util.EmailTestUtils;
import kr.modusplant.shared.kernel.common.util.NicknameTestUtils;
import kr.modusplant.shared.kernel.common.util.PasswordTestUtils;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static kr.modusplant.shared.util.VersionUtils.createVersion;
import static org.junit.jupiter.api.Assertions.*;

public class SignUpDataTest implements SignUpDataTestUtils, EmailTestUtils, PasswordTestUtils,
        NicknameTestUtils, AgreedTermVersionTestUtils {
    @Test
    @DisplayName("null 값으로 회원가입 정보 생성")
    public void testCreate_givenNullEmail_willThrowEmptyValueException() {
        // given
        EmptyValueException result = assertThrows(EmptyValueException.class, () ->
                SignUpData.create(null, testNormalUserPassword.getValue(),
                        testNormalUserNickname.getValue(), testAgreedTermsOfUse.getValue(),
                        testAgreedPrivacyPolicy.getValue(), testAgreedCommunityPolicy.getValue()));

        // when & then
        assertEquals(KernelErrorCode.EMPTY_EMAIL, result.getErrorCode());
    }

    @Test
    @DisplayName("형식에 맞지 않는 값으로 회원가입 정보 생성")
    public void testCreate_givenInvalidEmail_willThrowInvalidValueException() {
        // given
        InvalidValueException result = assertThrows(InvalidValueException.class, () ->
                SignUpData.create("testCredentials.getEmail()", testNormalUserPassword.getValue(),
                        testNormalUserNickname.getValue(), testAgreedTermsOfUse.getValue(),
                        testAgreedPrivacyPolicy.getValue(), testAgreedCommunityPolicy.getValue()));

        // when & then
        assertEquals(KernelErrorCode.INVALID_EMAIL_FORMAT, result.getErrorCode());
    }

    @Test
    @DisplayName("동일한 객체로 동등성 비교")
    void testEquals_givenSameObject_willReturnTrue() {
        // given
        SignUpData sign = TEST_NORMAL_SIGN_UP_DATA;

        // when & then
        assertEquals(sign, sign);
    }

    @Test
    @DisplayName("다른 객체로 동등성 비교")
    void testEquals_givenDifferentObject_willReturnFalse() {
        RuntimeException different = new RuntimeException();
        assertNotEquals(TEST_NORMAL_SIGN_UP_DATA, different);
    }

    @Test
    @DisplayName("같은 프로퍼티를 지닌 객체로 동등성 비교")
    void testEquals_givenSameProperties_willReturnTrue() {
        // given
        SignUpData signUpData = createSignUpData(testNormalUserEmail.getValue(), testNormalUserNickname.getValue(),
                testAgreedTermsOfUse.getValue(), testAgreedPrivacyPolicy.getValue(), testAgreedCommunityPolicy.getValue());

        // when & then
        assertEquals(TEST_NORMAL_SIGN_UP_DATA, signUpData);
        assertEquals(TEST_NORMAL_SIGN_UP_DATA.hashCode(), signUpData.hashCode());
    }

    @ParameterizedTest
    @MethodSource("provideSignUpDataWithOneDifferentProperty")
    @DisplayName("한 프로퍼티만 다른 객체로 동등성 비교")
    void testEquals_givenDifferentProperty_willReturnFalse(SignUpData signUpData) {
        assertNotEquals(TEST_NORMAL_SIGN_UP_DATA, signUpData);
    }

    private static Stream<SignUpData> provideSignUpDataWithOneDifferentProperty() {
        String email = testNormalUserEmail.getValue();
        String nickname = testNormalUserNickname.getValue();
        String termsOfUse = testAgreedTermsOfUse.getValue();
        String privacyPolicy = testAgreedPrivacyPolicy.getValue();
        String communityPolicy = testAgreedCommunityPolicy.getValue();
        String differentVersion = createVersion(9, 9, 9);

        return Stream.of(
                createSignUpData(testKakaoUserEmail.getValue(), nickname, termsOfUse, privacyPolicy, communityPolicy),
                createSignUpData(email, testKakaoUserNickname.getValue(), termsOfUse, privacyPolicy, communityPolicy),
                createSignUpData(email, nickname, differentVersion, privacyPolicy, communityPolicy),
                createSignUpData(email, nickname, termsOfUse, differentVersion, communityPolicy),
                createSignUpData(email, nickname, termsOfUse, privacyPolicy, differentVersion));
    }

    private static SignUpData createSignUpData(String email, String nickname, String termsOfUseVersion,
                                               String privacyPolicyVersion, String communityPolicyVersion) {
        return SignUpData.create(email, testNormalUserPassword.getValue(), nickname,
                termsOfUseVersion, privacyPolicyVersion, communityPolicyVersion);
    }
}
