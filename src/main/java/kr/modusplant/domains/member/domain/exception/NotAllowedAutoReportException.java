package kr.modusplant.domains.member.domain.exception;

import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.shared.exception.BusinessException;

public class NotAllowedAutoReportException extends BusinessException {
    public NotAllowedAutoReportException() {
        super(MemberErrorCode.NOT_ALLOWED_AUTO_REPORT);
    }
}
