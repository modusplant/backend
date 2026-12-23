package kr.modusplant.domains.comment.domain.exception;

import kr.modusplant.domains.comment.domain.exception.enums.CommentErrorCode;
import kr.modusplant.shared.exception.BusinessException;

public class WithdrawnCommentAuthorException extends BusinessException {
    public WithdrawnCommentAuthorException() {
        super(CommentErrorCode.WITHDRAWN_COMMENT_AUTHOR);
    }
}
