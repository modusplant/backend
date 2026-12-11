package kr.modusplant.infrastructure.security.exception;

import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import lombok.Getter;

@Getter
public class BannedException extends BusinessAuthenticationException {

    public BannedException() {
        super(SecurityErrorCode.BANNED);
    }

    public BannedException(String message) {
        super(SecurityErrorCode.BANNED, message);
    }
}
