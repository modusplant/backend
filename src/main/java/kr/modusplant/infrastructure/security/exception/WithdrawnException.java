package kr.modusplant.infrastructure.security.exception;

import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import lombok.Getter;

@Getter
public class WithdrawnException extends BusinessAuthenticationException {

    public WithdrawnException() {
        super(SecurityErrorCode.WITHDRAWN);
    }

    public WithdrawnException(String message) {
        super(SecurityErrorCode.WITHDRAWN, message);
    }
}
