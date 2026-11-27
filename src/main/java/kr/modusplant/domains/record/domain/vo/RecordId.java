package kr.modusplant.domains.record.domain.vo;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.EMPTY_RECORD_ID;
import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.INVALID_RECORD_ID;
import static kr.modusplant.shared.constant.Regex.PATTERN_ULID;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class RecordId {
    private final String value;

    public static RecordId create(String value) {
        if (StringUtils.isBlank(value)) {
            throw new EmptyValueException(EMPTY_RECORD_ID, "recordId");
        } else if (!PATTERN_ULID.matcher(value).matches()) {
            throw new InvalidValueException(INVALID_RECORD_ID, "recordId");
        }
        return new RecordId(value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof RecordId recordId)) return false;

        return new EqualsBuilder().append(getValue(), recordId.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
