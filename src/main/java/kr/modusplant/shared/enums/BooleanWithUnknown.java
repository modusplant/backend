package kr.modusplant.shared.enums;

import lombok.Getter;

@Getter
public enum BooleanWithUnknown {
    TRUE("true"),
    FALSE("false"),
    UNKNOWN("unknown");

    private final String value;

    BooleanWithUnknown(String value) {
        this.value = value;
    }

    public static BooleanWithUnknown fromNullableBoolean(Boolean nullableBoolean) {
        if (nullableBoolean == null) {
            return UNKNOWN;
        }
        return nullableBoolean ? TRUE : FALSE;
    }
}
