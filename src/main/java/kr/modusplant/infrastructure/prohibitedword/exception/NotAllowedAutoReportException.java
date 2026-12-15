package kr.modusplant.infrastructure.prohibitedword.exception;

import kr.modusplant.infrastructure.prohibitedword.exception.enums.ProhibitedWordErrorCode;
import kr.modusplant.shared.exception.BusinessException;

public class NotAllowedAutoReportException extends BusinessException {
    public NotAllowedAutoReportException() {
        super(ProhibitedWordErrorCode.NOT_ALLOWED_AUTO_REPORT);
    }
}
