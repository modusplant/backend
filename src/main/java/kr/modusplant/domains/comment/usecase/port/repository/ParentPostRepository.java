package kr.modusplant.domains.comment.usecase.port.repository;

import kr.modusplant.domains.comment.domain.vo.ParentPostId;

public interface ParentPostRepository {

    boolean isExists(ParentPostId parentPostId);

    boolean isDeletedSoftly(ParentPostId parentPostId);

    boolean isPublished(ParentPostId parentPostId);
}
