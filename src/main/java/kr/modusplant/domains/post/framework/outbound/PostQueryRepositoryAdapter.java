package kr.modusplant.domains.post.framework.outbound;

import jakarta.annotation.Nullable;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.domain.vo.PrimaryCategoryId;
import kr.modusplant.domains.post.domain.vo.SecondaryCategoryId;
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
    public List<PostSummaryReadModel> findByCategoryWithCursor(
            @Nullable PrimaryCategoryId primaryCategoryId, @Nullable List<SecondaryCategoryId> secondaryCategoryIds,
            UUID currentMemberUuid, @Nullable PostId cursorPostId, int size) {
        return postQueryJooqRepository.findByCategoryWithCursor(
                primaryCategoryId != null ? primaryCategoryId.getValue() : null,
                secondaryCategoryIds != null
                        ? secondaryCategoryIds.stream().map(SecondaryCategoryId::getValue).toList()
                        : null,
                currentMemberUuid,
                cursorPostId != null ? cursorPostId.getValue() : null,
                size);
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
