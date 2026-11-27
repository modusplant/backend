package kr.modusplant.domains.record.domain.vo;

import kr.modusplant.domains.record.domain.vo.nullobject.EmptyRecordDescription;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.RECORD_DESCRIPTION_OVER_LENGTH;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED, force = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class RecordDescription {
    private final String value;

    public static RecordDescription create(String value) {
        if (StringUtils.isBlank(value)) {
            return EmptyRecordDescription.create();
        } else if (value.length() > 60) {
            throw new InvalidValueException(RECORD_DESCRIPTION_OVER_LENGTH, "recordDescription");
        }
        return new RecordDescription(value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof RecordDescription recordDescription)) return false;

        return new EqualsBuilder().append(getValue(), recordDescription.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
