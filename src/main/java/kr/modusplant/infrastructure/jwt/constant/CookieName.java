package kr.modusplant.infrastructure.jwt.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CookieName {
    public static final String EMAIL_IDENTITY_TOKEN_COOKIE_NAME = "emailIdentityToken";
    public static final String REFRESH_TOKEN_COOKIE_NAME = "refreshToken";
    public static final String TEMP_TOKEN_COOKIE_NAME = "tempToken";
}
