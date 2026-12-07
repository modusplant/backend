package kr.modusplant.infrastructure.jwt.util;

import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TokenUtils {
    public static String getTokenFromAuthorizationHeader(String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new InvalidTokenException();
        }
        return auth.substring(7);
    }
}
