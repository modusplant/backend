package kr.modusplant.domains.record.domain.vo;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.EMPTY_RECORD_VIDEO;
import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.INVALID_RECORD_VIDEO_SIZE;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class RecordVideo {
    private final String originalFilename;
    private final String videoKey;
    private final String thumbnailKey;
    private final String contentType;
    private final long sizeBytes;

    public static RecordVideo create(String originalFilename, String videoKey, String thumbnailKey,
                                     String contentType, long sizeBytes) {
        if (StringUtils.isAnyBlank(originalFilename, videoKey, thumbnailKey, contentType)) {
            throw new EmptyValueException(EMPTY_RECORD_VIDEO, "recordVideo");
        } else if (sizeBytes <= 0) {
            throw new InvalidValueException(INVALID_RECORD_VIDEO_SIZE, "sizeBytes");
        }
        return new RecordVideo(originalFilename, videoKey, thumbnailKey, contentType, sizeBytes);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof RecordVideo recordVideo)) return false;

        return new EqualsBuilder()
                .append(getOriginalFilename(), recordVideo.getOriginalFilename())
                .append(getVideoKey(), recordVideo.getVideoKey())
                .append(getThumbnailKey(), recordVideo.getThumbnailKey())
                .append(getContentType(), recordVideo.getContentType())
                .append(getSizeBytes(), recordVideo.getSizeBytes())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getOriginalFilename())
                .append(getVideoKey())
                .append(getThumbnailKey())
                .append(getContentType())
                .append(getSizeBytes())
                .toHashCode();
    }
}
