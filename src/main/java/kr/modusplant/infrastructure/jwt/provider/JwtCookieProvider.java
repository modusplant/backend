package kr.modusplant.infrastructure.jwt.provider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

import static kr.modusplant.infrastructure.jwt.constant.CookieName.EMAIL_IDENTITY_TOKEN_COOKIE_NAME;
import static kr.modusplant.infrastructure.jwt.constant.CookieName.REFRESH_TOKEN_COOKIE_NAME;
import static kr.modusplant.infrastructure.jwt.constant.CookieName.TEMP_TOKEN_COOKIE_NAME;


/**
 * JWT 쿠키 제공 Provider
 * <p>
 * 기능 : JWT를 쿠키로 제공
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class JwtCookieProvider {
    @Value("${jwt.refresh_duration}")
    private long refreshDuration;

    public String generateRefreshTokenCookieAsString(String refreshToken) {
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(TimeUnit.MILLISECONDS.toSeconds(refreshDuration))
                .sameSite("Lax")
                .build();
        return refreshCookie.toString();
    }

    public String generateTempTokenCookieAsString(String tempToken, long durationMs) {
        ResponseCookie tempCookie = ResponseCookie.from(TEMP_TOKEN_COOKIE_NAME, tempToken)
                .httpOnly(true)
                .secure(true)
                .path("/api/v1/auth")
                .maxAge(TimeUnit.MILLISECONDS.toSeconds(durationMs))
                .sameSite("Lax")
                .build();
        return tempCookie.toString();
    }

    public String deleteTempTokenCookieAsString() {
        return ResponseCookie.from(TEMP_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(true)
                .path("/api/v1/auth")
                .maxAge(0)      // 즉시 만료
                .sameSite("Lax")
                .build()
                .toString();
    }

    public String generateEmailIdentityTokenCookieAsString(String emailIdentityToken) {
        return ResponseCookie.from(EMAIL_IDENTITY_TOKEN_COOKIE_NAME, emailIdentityToken)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(TimeUnit.MINUTES.toSeconds(5)) // 이메일 인증 토큰의 유효 기간과 동일
                .sameSite("Lax")
                .build()
                .toString();
    }

    public String deleteEmailIdentityTokenCookieAsString() {
        return ResponseCookie.from(EMAIL_IDENTITY_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build()
                .toString();
    }
}
