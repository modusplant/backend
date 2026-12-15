package kr.modusplant.infrastructure.prohibitedword.exception;

import kr.modusplant.infrastructure.prohibitedword.exception.enums.ProhibitedWordErrorCode;
import kr.modusplant.shared.exception.BusinessException;

public class NotAllowedAutoAbuseReportException extends BusinessException {
    public NotAllowedAutoAbuseReportException() {
        super(ProhibitedWordErrorCode.NOT_ALLOWED_AUTO_ABUSE_REPORT);
    }
}
