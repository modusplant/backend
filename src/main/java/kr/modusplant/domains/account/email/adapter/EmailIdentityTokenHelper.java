package kr.modusplant.domains.account.email.adapter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import kr.modusplant.domains.account.email.domain.exception.enums.EmailIdentityErrorCode;
import kr.modusplant.domains.account.email.usecase.request.EmailValidationRequest;
import kr.modusplant.infrastructure.jwt.enums.TokenScope;
import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import kr.modusplant.infrastructure.jwt.exception.TokenExpiredException;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Date;
import java.util.List;

import static kr.modusplant.infrastructure.jwt.enums.TokenScope.*;
import static kr.modusplant.shared.util.CastUtils.downcastToStringList;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailIdentityTokenHelper {

    // 메일 API 비밀키 설정
    @Value("${mail-api.jwt-secret-key}")
    private String MAIL_API_JWT_SECRET_KEY;

    private final String SCOPE = "scope";
    private final String VERIFY_CODE = "verifyCode";
    private final SecureRandom secureRandom;

    /**
     *  이메일 인증 관련 JWT 토큰 메소드
     */
    public String generateAuthCodeToken(String email, String verifyCode) {
        // 만료 시간 설정 (5분 뒤)
        Date now = new Date();
        Date expirationDate = new Date(now.getTime() + 5 * 60 * 1000);

        return Jwts.builder()
                .header()
                .type("JWT")
                .and()
                .claims()
                .issuedAt(now)
                .expiration(expirationDate)
                .add(SCOPE, List.of(AUTH_CODE_EMAIL.getValue()))
                .add("email", email)
                .add(VERIFY_CODE, verifyCode)
                .and()
                .signWith(Keys.hmacShaKeyFor(MAIL_API_JWT_SECRET_KEY.getBytes()))
                .compact();
    }

    // TODO : Spring Security 적용 후 필터에서 쿠키 검증 로직 추가된 후 테스트 필요
    public void validateAuthCodeToken(EmailValidationRequest verifyEmailRequest, String emailIdentityToken) {
        String verifyCode = verifyEmailRequest.verifyCode();
        String email = verifyEmailRequest.email();

        try {
            Claims claims = getClaims(emailIdentityToken);

            // JWT 범위 검증
            List<String> scope = downcastToStringList(claims.get(SCOPE));
            if (!scope.contains(AUTH_CODE_EMAIL.getValue())) {
                throw new InvalidTokenException();
            }

            // JWT 인증코드 검증
            String payloadVerifyCode = claims.get(VERIFY_CODE, String.class);

            // 인증코드, 이메일 일치 검증
            if (!verifyCode.equals(payloadVerifyCode)) {
                throw new InvalidValueException(EmailIdentityErrorCode.INVALID_EMAIL_VERIFY_CODE, "verifyCode");
            }
            if (!email.equals(claims.get("email", String.class))) {
                throw new InvalidValueException(EmailIdentityErrorCode.FORBIDDEN_EMAIL, "email");
            }
        } catch (ExpiredJwtException e) {
            throw new TokenExpiredException();
        } catch (Exception e) {
            throw new InvalidTokenException();
        }
    }

    public String generateResetPasswordToken(String email, String uuid, TokenScope scope) {
        // 만료 시간 설정 (5분 뒤)
        Date now = new Date();
        Date expirationDate = new Date(now.getTime() + 5 * 60 * 1000);

        return Jwts.builder()
                .header()
                .type("JWT")
                .and()
                .claims()
                .issuedAt(now)
                .expiration(expirationDate)
                .add(SCOPE, List.of(scope.getValue()))
                .add("email", email)
                .add("uuid", uuid)
                .and()
                .signWith(Keys.hmacShaKeyFor(MAIL_API_JWT_SECRET_KEY.getBytes()))
                .compact();
    }

    // TODO : Spring Security 적용 후 필터에서 쿠키 검증 로직 추가된 후 테스트 필요
    public void validateResetPasswordEmailToken(String email, String emailIdentityToken) {
        try {
            Claims claims = getClaims(emailIdentityToken);

            // JWT 범위 검증
            List<String> scope = downcastToStringList(claims.get(SCOPE));
            if (!scope.contains(RESET_PASSWORD_EMAIL.getValue())) {
                throw new InvalidTokenException();
            }

            // 이메일 일치 검증
            if (!email.equals(claims.get("email", String.class))) {
                throw new InvalidValueException(EmailIdentityErrorCode.FORBIDDEN_EMAIL, "email");
            }
        } catch (ExpiredJwtException e) {
            throw new TokenExpiredException();
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    // TODO : Spring Security 적용 후 필터에서 쿠키 검증 로직 추가된 후 테스트 필요
    public void validateResetPasswordInputToken(String emailIdentityToken) {
        try {
            Claims claims = getClaims(emailIdentityToken);

            // JWT 범위 검증
            List<String> scope = downcastToStringList(claims.get(SCOPE));
            if (!scope.contains(RESET_PASSWORD_INPUT.getValue())) {
                throw new InvalidTokenException();
            }
        } catch (ExpiredJwtException e) {
            throw new TokenExpiredException();
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    public Claims getClaims(String emailIdentityToken) {
        // JWT 토큰 파싱
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(MAIL_API_JWT_SECRET_KEY.getBytes()))
                .build()
                .parseSignedClaims(emailIdentityToken)
                .getPayload();
    }

    public String generateVerifyCode() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            int index = secureRandom.nextInt(characters.length());
            code.append(characters.charAt(index));
        }
        return code.toString();
    }
}
