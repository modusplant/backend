package kr.modusplant.domains.comment.domain.exception.enums;

import kr.modusplant.shared.exception.supers.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum CommentErrorCode implements ErrorCode {
    COMMENT_PAGE_SIZE_OUT_OF_RANGE(HttpStatus.BAD_REQUEST.value(), "comment_page_size_out_of_range", "댓글 페이지 크기가 올바른 값의 범위를 벗어났습니다"),

    DELETED_REPLY_TO_COMMENT(HttpStatus.BAD_REQUEST.value(), "deleted_reply_to_comment", "답글 대상 댓글이 삭제되었습니다"),

    EMPTY_COMMENT_AUTHOR(HttpStatus.BAD_REQUEST.value(), "empty_comment_author", "댓글 작성자의 값이 비어 있습니다"),
    EMPTY_COMMENT_PAGE_SIZE(HttpStatus.BAD_REQUEST.value(), "empty_comment_page_size", "댓글 페이지 크기가 비어 있습니다"),
    EMPTY_COMMENT_PATH(HttpStatus.BAD_REQUEST.value(), "empty_comment_path", "댓글의 경로 값이 비었습니다"),
    EMPTY_COMMENT_CONTENT(HttpStatus.BAD_REQUEST.value(), "empty_comment_content", "댓글의 내용이 비어 있습니다"),
    EMPTY_COMMENT_STATUS(HttpStatus.BAD_REQUEST.value(), "empty_comment_status", "댓글의 상태 값이 비어 있습니다"),
    EMPTY_POST_ID(HttpStatus.BAD_REQUEST.value(), "empty_post_id", "게시글의 식별자 값이 비었습니다"),
    EMPTY_REPLY_TO_COMMENT_PATH(HttpStatus.BAD_REQUEST.value(), "empty_reply_to_comment_path", "답글 대상 댓글의 경로 값이 비었습니다"),

    INVALID_COMMENT_AUTHOR_ID(HttpStatus.BAD_REQUEST.value(), "invalid_comment_author_id", "댓글 작성자 식별자의 형식이 올바르지 않습니다"),
    INVALID_COMMENT_CONTENT(HttpStatus.BAD_REQUEST.value(), "invalid_comment_content", "댓글의 길이가 300자를 초과했습니다"),
    INVALID_COMMENT_PATH_DEPTH(HttpStatus.BAD_REQUEST.value(), "invalid_comment_path_depth", "댓글 경로의 깊이가 3 이상입니다"),
    INVALID_COMMENT_PATH_FORMAT(HttpStatus.BAD_REQUEST.value(), "invalid_comment_path_format", "댓글 경로의 형식이 올바르지 않습니다"),
    INVALID_COMMENT_PATH_INDEX(HttpStatus.BAD_REQUEST.value(), "invalid_comment_path_index", "댓글 경로가 1 기반 인덱스를 따르지 않습니다"),
    INVALID_COMMENT_STATUS(HttpStatus.BAD_REQUEST.value(), "invalid_comment_status", "댓글의 상태가 올바르지 않습니다"),
    INVALID_POST_ID(HttpStatus.BAD_REQUEST.value(), "invalid_post_id", "게시글 식별자의 형식이 올바르지 않습니다"),
    INVALID_REPLY_TO_COMMENT_PATH(HttpStatus.BAD_REQUEST.value(), "invalid_reply_to_comment_path", "답글 대상 댓글의 경로가 올바르지 않습니다"),

    NOT_FOUND_COMMENT_AUTHOR(HttpStatus.NOT_FOUND.value(), "not_found_comment_author", "댓글 작성자를 찾을 수 없습니다"),
    NOT_FOUND_PARENT_POST(HttpStatus.NOT_FOUND.value(), "not_found_parent_post", "댓글이 작성된 게시글을 찾을 수 없습니다"),
    NOT_FOUND_PARENT_COMMENT(HttpStatus.NOT_FOUND.value(), "not_exist_parent_comment", "댓글의 부모 댓글을 찾을 수 없습니다"),

    NOT_PUBLISHED_POST(HttpStatus.CONFLICT.value(), "not_published_post", "게시글이 출간된 상태가 아닙니다"),

    NOT_WRITTEN_COMMENT_BY_AUTHOR(HttpStatus.FORBIDDEN.value(), "not_written_comment_by_author", "댓글을 작성한 저자가 아닙니다"),

    WITHDRAWN_COMMENT_AUTHOR(HttpStatus.BAD_REQUEST.value(), "withdrawn_comment_author", "댓글을 작성한 회원이 탈퇴했습니다"),
    WITHDRAWN_REPLY_TO_COMMENT_AUTHOR(HttpStatus.BAD_REQUEST.value(), "withdrawn_reply_to_comment_author", "답글 대상 댓글을 작성한 회원이 탈퇴했습니다"),
    ;

    private final int httpStatus;
    private final String code;
    private final String message;
}
