package kr.modusplant.domains.record.domain.exception.enums;

import kr.modusplant.shared.exception.supers.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum RecordErrorCode implements ErrorCode {
    RECORD_ACCESS_DENIED(HttpStatus.FORBIDDEN.value(), "record_access_denied", "기록에 대한 접근 권한이 없습니다."),
    INVALID_VIDEO_DURATION(HttpStatus.BAD_REQUEST.value(), "invalid_video_duration", "영상 길이가 허용 범위를 벗어났습니다."),
    UNSUPPORTED_VIDEO_CODEC(HttpStatus.BAD_REQUEST.value(), "unsupported_video_codec", "지원되지 않는 영상 코덱입니다."),
    VIDEO_RESOLUTION_TOO_LARGE(HttpStatus.BAD_REQUEST.value(), "video_resolution_too_large", "영상 해상도가 허용 범위를 초과했습니다."),
    VIDEO_FILE_NOT_FOUND(HttpStatus.BAD_REQUEST.value(), "video_file_not_found", "업로드된 영상 파일을 찾을 수 없습니다."),
    THUMBNAIL_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR.value(), "thumbnail_generation_failed", "썸네일 생성에 실패했습니다."),
    EMPTY_RECORD_ID(HttpStatus.BAD_REQUEST.value(), "empty_record_id", "기록 식별자가 비어 있습니다."),
    INVALID_RECORD_ID(HttpStatus.BAD_REQUEST.value(), "invalid_record_id", "기록 식별자의 형식이 올바르지 않습니다."),
    EMPTY_RECORD_AUTHOR_ID(HttpStatus.BAD_REQUEST.value(), "empty_record_author_id", "기록 작성자 식별자가 비어 있습니다."),
    RECORD_DESCRIPTION_OVER_LENGTH(HttpStatus.BAD_REQUEST.value(), "record_description_over_length", "기록 설명이 최대 길이를 초과했습니다."),
    EMPTY_RECORD_VIDEO(HttpStatus.BAD_REQUEST.value(), "empty_record_video", "기록 영상 정보가 비어 있습니다."),
    INVALID_RECORD_VIDEO_SIZE(HttpStatus.BAD_REQUEST.value(), "invalid_record_video_size", "기록 영상 크기가 올바르지 않습니다."),
    EMPTY_RECORD_PUBLISHED_STATUS(HttpStatus.BAD_REQUEST.value(), "empty_record_published_status", "기록 공개 상태가 비어 있습니다.");

    private final int httpStatus;
    private final String code;
    private final String message;
}
