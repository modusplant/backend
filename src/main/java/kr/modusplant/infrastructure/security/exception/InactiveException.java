package kr.modusplant.infrastructure.security.exception;

import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import lombok.Getter;

@Getter
public class InactiveException extends BusinessAuthenticationException {

    public InactiveException() {
        super(SecurityErrorCode.INACTIVE);
    }

    public InactiveException(String message) {
        super(SecurityErrorCode.INACTIVE, message);
    }
}
