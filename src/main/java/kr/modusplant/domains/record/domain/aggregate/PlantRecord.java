package kr.modusplant.domains.record.domain.aggregate;

import kr.modusplant.domains.record.domain.enums.RecordPublishedStatus;
import kr.modusplant.domains.record.domain.vo.RecordAuthorId;
import kr.modusplant.domains.record.domain.vo.RecordDescription;
import kr.modusplant.domains.record.domain.vo.RecordId;
import kr.modusplant.domains.record.domain.vo.RecordVideo;
import kr.modusplant.shared.exception.EmptyValueException;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.*;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PlantRecord {
    private final RecordId recordId;
    private final RecordAuthorId authorId;
    private final RecordDescription description;
    private final RecordVideo video;
    private final RecordPublishedStatus publishedStatus;

    public static PlantRecord create(RecordId recordId, RecordAuthorId authorId, RecordDescription description,
                                     RecordVideo video, RecordPublishedStatus publishedStatus) {
        if (recordId == null) {
            throw new EmptyValueException(EMPTY_RECORD_ID, "recordId");
        } else if (authorId == null) {
            throw new EmptyValueException(EMPTY_RECORD_AUTHOR_ID, "recordAuthorId");
        } else if (video == null) {
            throw new EmptyValueException(EMPTY_RECORD_VIDEO, "recordVideo");
        } else if (publishedStatus == null) {
            throw new EmptyValueException(EMPTY_RECORD_PUBLISHED_STATUS, "recordPublishedStatus");
        }
        return new PlantRecord(recordId, authorId,
                description == null ? RecordDescription.create(null) : description, video, publishedStatus);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof PlantRecord plantRecord)) return false;

        return new EqualsBuilder().append(getRecordId(), plantRecord.getRecordId()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getRecordId()).toHashCode();
    }
}
