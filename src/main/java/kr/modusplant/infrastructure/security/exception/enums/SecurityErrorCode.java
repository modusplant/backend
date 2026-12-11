package kr.modusplant.infrastructure.security.exception.enums;

import kr.modusplant.shared.exception.supers.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum SecurityErrorCode implements ErrorCode {

    AUTHENTICATION_FAILED(HttpStatus.UNAUTHORIZED.value(), "authentication_failed", "인증에 실패했습니다"),
    AUTHORIZATION_FAILED(HttpStatus.FORBIDDEN.value(), "authorization_failed", "인가에 실패했습니다"),

    BAD_CREDENTIALS(HttpStatus.UNAUTHORIZED.value(), "bad_credentials", "인증에 필요한 요건이 없거나 부족합니다"),
    BAD_EMAIL_FORMAT(HttpStatus.UNAUTHORIZED.value(), "bad_email_format", "이메일의 값이 형식에 어긋납니다"),
    BAD_PASSWORD(HttpStatus.UNAUTHORIZED.value(), "bad_password", "비밀번호가 틀렸습니다"),
    BAD_PASSWORD_FORMAT(HttpStatus.UNAUTHORIZED.value(), "bad_password_format", "비밀번호의 값이 형식에 어긋납니다"),

    ACCESS_DENIED(HttpStatus.FORBIDDEN.value(), "access_denied", "접근이 거부되었습니다"),
    BANNED(HttpStatus.UNAUTHORIZED.value(), "banned", "밴 처리 된 계정입니다"),
    DELETED(HttpStatus.UNAUTHORIZED.value(), "deleted", "삭제된 계정입니다"),
    DISABLED_BY_LINKING(HttpStatus.UNAUTHORIZED.value(), "disabled_by_linking", "계정 연동으로 인해 비활성화된 계정입니다"),
    INACTIVE(HttpStatus.UNAUTHORIZED.value(), "inactive", "비활성화된 계정입니다"),

    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED.value(), "expired_token", "인증 요건이 만료되었습니다"),
    BLACKLISTED_TOKEN(HttpStatus.UNAUTHORIZED.value(), "blacklisted_token", "인증 요건이 사용될 수 있는 상태가 아닙니다"),
    INVALID_TOKEN_FORMAT(HttpStatus.UNAUTHORIZED.value(), "invalid_token_format", "유효한 인증 요건의 형식이 아닙니다"),

    FORBIDDEN_KAKAO_LINKED_ACCOUNT(HttpStatus.CONFLICT.value(), "forbidden_kakao_linked_account", "Kakao 계정과 연동된 계정이므로 일반 로그인을 할 수 없습니다"),
    FORBIDDEN_GOOGLE_LINKED_ACCOUNT(HttpStatus.CONFLICT.value(), "forbidden_google_linked_account", "Google 계정과 연동된 계정이므로 일반 로그인을 할 수 없습니다"),

    ;

    private final int httpStatus;
    private final String code;
    private final String message;

}
