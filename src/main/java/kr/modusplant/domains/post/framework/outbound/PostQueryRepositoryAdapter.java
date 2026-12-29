package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.framework.outbound.jooq.repository.PostQueryJooqRepository;
import kr.modusplant.domains.post.usecase.port.repository.PostQueryRepository;
import kr.modusplant.domains.post.usecase.record.PostDetailDataReadModel;
import kr.modusplant.domains.post.usecase.record.PostDetailReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PostQueryRepositoryAdapter implements PostQueryRepository {
    private final PostQueryJooqRepository postQueryJooqRepository;

    @Override
    public List<PostSummaryReadModel> findByCategoryWithCursor(Integer primaryCategoryId, List<Integer> secondaryCategoryIds, UUID currentMemberUuid, String cursorUlid, int size) {
        return postQueryJooqRepository.findByCategoryWithCursor(
                primaryCategoryId, secondaryCategoryIds, currentMemberUuid, cursorUlid, size);
    }

    @Override
    public Optional<PostDetailReadModel> findPostDetailByPostId(PostId postId, UUID currentMemberUuid) {
        return postQueryJooqRepository.findPostDetailByPostUlid(postId.getValue(), currentMemberUuid);
    }

    @Override
    public Optional<PostDetailDataReadModel> findPostDetailDataByPostId(PostId postId) {
        return postQueryJooqRepository.findPostDetailDataByPostUlid(postId.getValue());
    }
}
