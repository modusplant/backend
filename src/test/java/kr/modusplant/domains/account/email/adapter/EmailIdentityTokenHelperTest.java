package kr.modusplant.domains.account.email.adapter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import kr.modusplant.domains.account.email.common.util.usecase.request.EmailValidationRequestTestUtils;
import kr.modusplant.domains.account.email.domain.exception.enums.EmailIdentityErrorCode;
import kr.modusplant.infrastructure.jwt.enums.TokenScope;
import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import kr.modusplant.infrastructure.jwt.exception.TokenExpiredException;
import kr.modusplant.infrastructure.jwt.exception.enums.AuthTokenErrorCode;
import kr.modusplant.shared.exception.InvalidValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static kr.modusplant.domains.account.email.common.constant.EmailIdentityConstant.TEST_EMAIL_IDENTITY_VERIFY_CODE;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_ADMIN_EMAIL;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_EMAIL;
import static kr.modusplant.infrastructure.jwt.enums.TokenScope.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class EmailIdentityTokenHelperTest implements EmailValidationRequestTestUtils {
    private static final String SECRET_KEY = "test-mail-api-jwt-secret-key-for-unit-test";
    private static final String FOREIGN_SECRET_KEY = "foreign-mail-api-jwt-secret-key-for-unit-test";
    private static final String TEST_UUID = UUID.randomUUID().toString();

    private final EmailIdentityTokenHelper tokenHelper = createTokenHelper(SECRET_KEY);
    private final EmailIdentityTokenHelper foreignTokenHelper = createTokenHelper(FOREIGN_SECRET_KEY);

    private static EmailIdentityTokenHelper createTokenHelper(String secretKey) {
        EmailIdentityTokenHelper helper = new EmailIdentityTokenHelper(mock(SecureRandom.class));
        ReflectionTestUtils.setField(helper, "MAIL_API_JWT_SECRET_KEY", secretKey);
        return helper;
    }

    private static String createExpiredToken(TokenScope scope) {
        return Jwts.builder()
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .claim("scope", List.of(scope.getValue()))
                .signWith(Keys.hmacShaKeyFor(SECRET_KEY.getBytes()))
                .compact();
    }

    private String createResetPasswordToken(TokenScope scope) {
        return tokenHelper.generateResetPasswordToken(MEMBER_AUTH_BASIC_USER_EMAIL, TEST_UUID, scope);
    }

    @Nested
    @DisplayName("인증 코드 토큰 검증")
    class ValidateAuthCodeToken {
        @Test
        @DisplayName("유효한 토큰이 주어지면 토큰 검증 수행")
        void testValidateAuthCodeToken_givenValidToken_willValidateToken() {
            // given
            String token = tokenHelper.generateAuthCodeToken(
                    MEMBER_AUTH_BASIC_USER_EMAIL, TEST_EMAIL_IDENTITY_VERIFY_CODE);

            // when & then
            assertDoesNotThrow(() -> tokenHelper.validateAuthCodeToken(testEmailValidationRequest, token));
        }

        @Test
        @DisplayName("일치하지 않는 인증 코드가 주어지면 예외 반환")
        void testValidateAuthCodeToken_givenMismatchedVerifyCode_willThrowException() {
            // given
            String token = tokenHelper.generateAuthCodeToken(MEMBER_AUTH_BASIC_USER_EMAIL, "Zz98Yy");

            // when
            InvalidValueException exception = assertThrows(InvalidValueException.class,
                    () -> tokenHelper.validateAuthCodeToken(testEmailValidationRequest, token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(EmailIdentityErrorCode.INVALID_EMAIL_VERIFY_CODE);
        }

        @Test
        @DisplayName("일치하지 않는 이메일이 주어지면 예외 반환")
        void testValidateAuthCodeToken_givenMismatchedEmail_willThrowException() {
            // given
            String token = tokenHelper.generateAuthCodeToken(
                    MEMBER_AUTH_BASIC_ADMIN_EMAIL, TEST_EMAIL_IDENTITY_VERIFY_CODE);

            // when
            InvalidValueException exception = assertThrows(InvalidValueException.class,
                    () -> tokenHelper.validateAuthCodeToken(testEmailValidationRequest, token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(EmailIdentityErrorCode.FORBIDDEN_EMAIL);
        }

        @Test
        @DisplayName("범위가 다른 토큰이 주어지면 예외 반환")
        void testValidateAuthCodeToken_givenTokenOfOtherScope_willThrowException() {
            // given
            String token = createResetPasswordToken(RESET_PASSWORD_INPUT);

            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenHelper.validateAuthCodeToken(testEmailValidationRequest, token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }

        @Test
        @DisplayName("만료된 토큰이 주어지면 예외 반환")
        void testValidateAuthCodeToken_givenExpiredToken_willThrowException() {
            // given
            String token = createExpiredToken(AUTH_CODE_EMAIL);

            // when
            TokenExpiredException exception = assertThrows(TokenExpiredException.class,
                    () -> tokenHelper.validateAuthCodeToken(testEmailValidationRequest, token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }

        @Test
        @DisplayName("다른 키로 서명된 토큰이 주어지면 예외 반환")
        void testValidateAuthCodeToken_givenTokenSignedWithOtherKey_willThrowException() {
            // given
            String token = foreignTokenHelper.generateAuthCodeToken(
                    MEMBER_AUTH_BASIC_USER_EMAIL, TEST_EMAIL_IDENTITY_VERIFY_CODE);

            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenHelper.validateAuthCodeToken(testEmailValidationRequest, token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "malformed-token"})
        @DisplayName("형식이 잘못된 토큰이 주어지면 예외 반환")
        void testValidateAuthCodeToken_givenMalformedToken_willThrowException(String token) {
            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenHelper.validateAuthCodeToken(testEmailValidationRequest, token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }
    }

    @Nested
    @DisplayName("비밀번호 재설정 입력 토큰 검증")
    class ValidateResetPasswordInputToken {
        @Test
        @DisplayName("유효한 토큰이 주어지면 토큰 검증 수행")
        void testValidateResetPasswordInputToken_givenValidToken_willValidateToken() {
            // given
            String token = createResetPasswordToken(RESET_PASSWORD_INPUT);

            // when & then
            assertDoesNotThrow(() -> tokenHelper.validateResetPasswordInputToken(token));
        }

        @Test
        @DisplayName("범위가 다른 토큰이 주어지면 예외 반환")
        void testValidateResetPasswordInputToken_givenTokenOfOtherScope_willThrowException() {
            // given
            String token = tokenHelper.generateAuthCodeToken(
                    MEMBER_AUTH_BASIC_USER_EMAIL, TEST_EMAIL_IDENTITY_VERIFY_CODE);

            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenHelper.validateResetPasswordInputToken(token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }

        @Test
        @DisplayName("만료된 토큰이 주어지면 예외 반환")
        void testValidateResetPasswordInputToken_givenExpiredToken_willThrowException() {
            // given
            String token = createExpiredToken(RESET_PASSWORD_INPUT);

            // when
            TokenExpiredException exception = assertThrows(TokenExpiredException.class,
                    () -> tokenHelper.validateResetPasswordInputToken(token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }

        @Test
        @DisplayName("다른 키로 서명된 토큰이 주어지면 예외 반환")
        void testValidateResetPasswordInputToken_givenTokenSignedWithOtherKey_willThrowException() {
            // given
            String token = foreignTokenHelper.generateResetPasswordToken(
                    MEMBER_AUTH_BASIC_USER_EMAIL, TEST_UUID, RESET_PASSWORD_INPUT);

            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenHelper.validateResetPasswordInputToken(token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "malformed-token"})
        @DisplayName("형식이 잘못된 토큰이 주어지면 예외 반환")
        void testValidateResetPasswordInputToken_givenMalformedToken_willThrowException(String token) {
            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenHelper.validateResetPasswordInputToken(token));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
        }
    }
}
