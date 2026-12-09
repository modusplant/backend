package kr.modusplant.domains.account.email.framework.inbound.web.rest;

import kr.modusplant.domains.account.email.adapter.controller.EmailIdentityController;
import kr.modusplant.domains.account.email.common.util.usecase.request.EmailIdentityRequestTestUtils;
import kr.modusplant.domains.account.email.common.util.usecase.request.EmailValidationRequestTestUtils;
import kr.modusplant.domains.account.email.common.util.usecase.request.InputValidationRequestTestUtils;
import kr.modusplant.infrastructure.jwt.provider.JwtCookieProvider;
import kr.modusplant.shared.framework.jackson.http.response.DataResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static kr.modusplant.domains.account.email.common.constant.EmailIdentityConstant.TEST_EMAIL_IDENTITY_TOKEN;
import static kr.modusplant.infrastructure.jwt.constant.CookieName.EMAIL_IDENTITY_TOKEN_COOKIE_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class EmailIdentityRestControllerTest implements EmailIdentityRequestTestUtils, EmailValidationRequestTestUtils,
        InputValidationRequestTestUtils {
    private final EmailIdentityController emailIdentityController = mock(EmailIdentityController.class);
    private final JwtCookieProvider jwtCookieProvider = mock(JwtCookieProvider.class);
    private final EmailIdentityRestController emailIdentityRestController = new EmailIdentityRestController(
            emailIdentityController, jwtCookieProvider
    );

    private static final String EMAIL_IDENTITY_COOKIE =
            EMAIL_IDENTITY_TOKEN_COOKIE_NAME + "=" + TEST_EMAIL_IDENTITY_TOKEN + "; Secure; HttpOnly";
    private static final String EXPIRED_EMAIL_IDENTITY_COOKIE =
            EMAIL_IDENTITY_TOKEN_COOKIE_NAME + "=; Max-Age=0; Secure; HttpOnly";

    @Test
    @DisplayName("인증 코드 메일 전송 요청이 주어지면 이메일 인증 토큰 쿠키를 담은 ResponseEntity 반환")
    void testSendAuthCodeEmail_givenRequest_willReturnResponseEntity() {
        // given
        given(emailIdentityController.sendAuthCodeEmail(testEmailIdentityRequest)).willReturn(TEST_EMAIL_IDENTITY_TOKEN);
        given(jwtCookieProvider.generateEmailIdentityTokenCookieAsString(TEST_EMAIL_IDENTITY_TOKEN))
                .willReturn(EMAIL_IDENTITY_COOKIE);

        // when
        ResponseEntity<DataResponse<?>> response = emailIdentityRestController.sendAuthCodeEmail(testEmailIdentityRequest);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).containsExactly(EMAIL_IDENTITY_COOKIE);
    }

    @Test
    @DisplayName("인증 코드 검증 요청과 토큰이 주어지면 ResponseEntity 반환")
    void testVerifyAuthCodeEmail_givenRequestAndToken_willReturnResponseEntity() {
        // when
        ResponseEntity<DataResponse<?>> response =
                emailIdentityRestController.verifyAuthCodeEmail(testEmailValidationRequest, TEST_EMAIL_IDENTITY_TOKEN);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(emailIdentityController).verifyAuthCodeEmail(testEmailValidationRequest, TEST_EMAIL_IDENTITY_TOKEN);
    }

    @Test
    @DisplayName("비밀번호 재설정 UUID가 주어지면 이메일 인증 토큰 쿠키를 담은 ResponseEntity 반환")
    void testVerifyResetPasswordEmail_givenUuid_willReturnResponseEntity() {
        // given
        UUID uuid = UUID.randomUUID();
        given(emailIdentityController.verifyResetPasswordEmail(uuid)).willReturn(TEST_EMAIL_IDENTITY_TOKEN);
        given(jwtCookieProvider.generateEmailIdentityTokenCookieAsString(TEST_EMAIL_IDENTITY_TOKEN))
                .willReturn(EMAIL_IDENTITY_COOKIE);

        // when
        ResponseEntity<DataResponse<?>> response = emailIdentityRestController.verifyResetPasswordEmail(uuid);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).containsExactly(EMAIL_IDENTITY_COOKIE);
    }

    @Test
    @DisplayName("비밀번호 재설정 입력과 토큰이 주어지면 만료된 이메일 인증 토큰 쿠키를 담은 ResponseEntity 반환")
    void testVerifyResetPasswordInput_givenRequestAndToken_willReturnResponseEntity() {
        // given
        given(jwtCookieProvider.deleteEmailIdentityTokenCookieAsString()).willReturn(EXPIRED_EMAIL_IDENTITY_COOKIE);

        // when
        ResponseEntity<DataResponse<?>> response =
                emailIdentityRestController.verifyResetPasswordInput(testInputValidationRequest, TEST_EMAIL_IDENTITY_TOKEN);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).containsExactly(EXPIRED_EMAIL_IDENTITY_COOKIE);
        verify(emailIdentityController).verifyResetPasswordInput(testInputValidationRequest, TEST_EMAIL_IDENTITY_TOKEN);
    }
}
