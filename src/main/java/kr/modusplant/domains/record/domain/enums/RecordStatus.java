package kr.modusplant.domains.record.domain.enums;

import lombok.Getter;

@Getter
public enum RecordStatus {
    PUBLISHED("PUBLISHED"),
    HIDDEN("HIDDEN"),
    BLOCKED("BLOCKED"),
    DELETED("DELETED");

    private final String value;

    RecordStatus(String value) {
        this.value = value;
    }
}
