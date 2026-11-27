package kr.modusplant.domains.record.domain.vo;

import kr.modusplant.shared.exception.EmptyValueException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import java.util.UUID;

import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.EMPTY_RECORD_AUTHOR_ID;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class RecordAuthorId {
    private final UUID value;

    public static RecordAuthorId create(UUID value) {
        if (value == null) {
            throw new EmptyValueException(EMPTY_RECORD_AUTHOR_ID, "recordAuthorId");
        }
        return new RecordAuthorId(value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof RecordAuthorId recordAuthorId)) return false;

        return new EqualsBuilder().append(getValue(), recordAuthorId.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
