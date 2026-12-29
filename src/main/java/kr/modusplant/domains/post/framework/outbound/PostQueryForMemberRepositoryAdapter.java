package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.post.domain.vo.PostAuthorId;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.framework.outbound.jooq.repository.PostQueryForMemberJooqRepository;
import kr.modusplant.domains.post.usecase.port.repository.PostQueryForMemberRepository;
import kr.modusplant.domains.post.usecase.record.DraftPostReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PostQueryForMemberRepositoryAdapter implements PostQueryForMemberRepository {
    private final PostQueryForMemberJooqRepository postQueryForMemberJooqRepository;

    @Override
    public Page<PostSummaryReadModel> findPublishedByAuthMemberWithOffset(PostAuthorId postAuthorId, int page, int size) {
        return postQueryForMemberJooqRepository.findPublishedByAuthMemberWithOffset(postAuthorId.getValue(), page, size);
    }

    @Override
    public Page<DraftPostReadModel> findDraftByAuthMemberWithOffset(PostAuthorId postAuthorId, int page, int size) {
        return postQueryForMemberJooqRepository.findDraftByAuthMemberWithOffset(postAuthorId.getValue(), page, size);
    }

    @Override
    public List<PostSummaryReadModel> findByIds(List<PostId> postIds, UUID currentMemberUuid) {
        if (postIds == null) {
            return List.of();
        }
        return postQueryForMemberJooqRepository.findByPostUlids(
                postIds.stream().map(PostId::getValue).toList(), currentMemberUuid);
    }

    @Override
    public Page<PostSummaryReadModel> findLikedByMemberWithOffset(UUID currentMemberUuid, int page, int size) {
        return postQueryForMemberJooqRepository.findLikedByMemberWithOffset(currentMemberUuid, page, size);
    }

    @Override
    public Page<PostSummaryReadModel> findBookmarkedByMemberWithOffset(UUID currentMemberUuid, int page, int size) {
        return postQueryForMemberJooqRepository.findBookmarkedByMemberWithOffset(currentMemberUuid, page, size);
    }
}
