package kr.modusplant.infrastructure.jwt.enums;

import lombok.Getter;

@Getter
public enum JwtTokenType {
    ACCESS("at+jwt"),
    REFRESH("rt+jwt"),
    SOCIAL_TEMP("social-temp+jwt"),
    UPLOAD_RECORD("upload-record+jwt");

    private final String value;

    JwtTokenType(String value) {
        this.value = value;
    }
}
