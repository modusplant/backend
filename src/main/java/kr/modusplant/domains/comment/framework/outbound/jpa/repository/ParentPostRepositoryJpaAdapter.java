package kr.modusplant.domains.comment.framework.outbound.jpa.repository;

import kr.modusplant.domains.comment.domain.vo.ParentPostId;
import kr.modusplant.domains.comment.usecase.port.repository.ParentPostRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_POST;

@Repository
@RequiredArgsConstructor
public class ParentPostRepositoryJpaAdapter implements ParentPostRepository {
    private final PostJpaRepository postRepository;

    @Override
    public boolean isExists(ParentPostId parentPostId) {
        return postRepository.existsByUlid(parentPostId.getValue());
    }

    @Override
    public boolean isDeletedSoftly(ParentPostId parentPostId) {
        return postRepository.findByUlid(parentPostId.getValue())
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_POST, "post"))
                .getIsDeletedSoftly().equals(true);
    }

    @Override
    public boolean isPublished(ParentPostId parentPostId) {
        return postRepository.findByUlid(parentPostId.getValue())
                .map(PostEntity::getIsPublished)
                .map(Boolean.TRUE::equals)
                .orElse(false);
    }
}
