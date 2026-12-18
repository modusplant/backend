package kr.modusplant.domains.comment.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.UUID;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CommentRegisterRollbackEvent {
    private final UUID authorId;
    private final String postUlid;
    private final String requestedCommentPath;

    public static CommentRegisterRollbackEvent create(UUID authorId, String postUlid, String requestedCommentPath) {
        if (authorId == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "authorId");
        }
        if (StringUtils.isBlank(postUlid)) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "postUlid");
        }
        if (StringUtils.isBlank(requestedCommentPath)) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "requestedCommentPath");
        }
        return new CommentRegisterRollbackEvent(authorId, postUlid, requestedCommentPath);
    }
}
