package kr.modusplant.domains.comment.domain.exception;

import kr.modusplant.domains.comment.domain.exception.enums.CommentErrorCode;
import kr.modusplant.shared.exception.BusinessException;

public class WithdrawnReplyToCommentAuthorException extends BusinessException {
    public WithdrawnReplyToCommentAuthorException() {
        super(CommentErrorCode.WITHDRAWN_REPLY_TO_COMMENT_AUTHOR);
    }
}
