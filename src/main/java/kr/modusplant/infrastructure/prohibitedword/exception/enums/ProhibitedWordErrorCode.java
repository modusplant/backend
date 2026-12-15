package kr.modusplant.infrastructure.prohibitedword.exception.enums;

import kr.modusplant.shared.exception.supers.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ProhibitedWordErrorCode implements ErrorCode {
    NOT_ALLOWED_AUTO_ABUSE_REPORT(HttpStatus.INTERNAL_SERVER_ERROR.value(), "not_allowed_auto_abuse_report", "비활성화된 탐지 결과로는 자동 신고를 할 수 없습니다"),
    ;

    private final int httpStatus;
    private final String code;
    private final String message;
}
