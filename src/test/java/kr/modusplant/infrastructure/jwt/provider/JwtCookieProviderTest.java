package kr.modusplant.infrastructure.jwt.provider;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.account.email.common.constant.EmailIdentityConstant.TEST_EMAIL_IDENTITY_TOKEN;
import static kr.modusplant.infrastructure.jwt.constant.CookieName.EMAIL_IDENTITY_TOKEN_COOKIE_NAME;
import static org.assertj.core.api.Assertions.assertThat;

class JwtCookieProviderTest {
    private final JwtCookieProvider jwtCookieProvider = new JwtCookieProvider();

    @Test
    @DisplayName("이메일 인증 토큰이 주어지면 Secure 쿠키 String 반환")
    void testGenerateEmailIdentityTokenCookieAsString_givenToken_willReturnString() {
        // when
        String cookie = jwtCookieProvider.generateEmailIdentityTokenCookieAsString(TEST_EMAIL_IDENTITY_TOKEN);

        // then
        assertThat(cookie)
                .startsWith(EMAIL_IDENTITY_TOKEN_COOKIE_NAME + "=" + TEST_EMAIL_IDENTITY_TOKEN)
                .contains("Path=/", "Max-Age=300", "Secure", "HttpOnly", "SameSite=Lax");
    }

    @Test
    @DisplayName("만료된 이메일 인증 토큰 Secure 쿠키 String 반환")
    void testDeleteEmailIdentityTokenCookieAsString_givenNothing_willReturnString() {
        // when
        String cookie = jwtCookieProvider.deleteEmailIdentityTokenCookieAsString();

        // then
        assertThat(cookie)
                .startsWith(EMAIL_IDENTITY_TOKEN_COOKIE_NAME + "=;")
                .contains("Path=/", "Max-Age=0", "Secure", "HttpOnly", "SameSite=Lax");
    }
}
