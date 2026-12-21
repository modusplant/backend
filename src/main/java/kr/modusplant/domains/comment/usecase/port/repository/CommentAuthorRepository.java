package kr.modusplant.domains.comment.usecase.port.repository;

import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;

public interface CommentAuthorRepository {
    boolean isExists(CommentAuthorId commentAuthorId);
}
