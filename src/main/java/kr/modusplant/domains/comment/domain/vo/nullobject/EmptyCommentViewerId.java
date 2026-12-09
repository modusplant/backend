package kr.modusplant.domains.comment.domain.vo.nullobject;

import kr.modusplant.domains.comment.domain.vo.CommentViewerId;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmptyCommentViewerId extends CommentViewerId {
    public static EmptyCommentViewerId create() {
        return instance;
    }
    private static final EmptyCommentViewerId instance = new EmptyCommentViewerId();

    @Override
    public UUID getValue() {
        return null;
    }
}
