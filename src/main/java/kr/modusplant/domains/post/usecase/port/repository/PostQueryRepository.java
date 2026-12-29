package kr.modusplant.domains.post.usecase.port.repository;

import jakarta.annotation.Nullable;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.domain.vo.PrimaryCategoryId;
import kr.modusplant.domains.post.domain.vo.SecondaryCategoryId;
import kr.modusplant.domains.post.usecase.record.PostDetailDataReadModel;
import kr.modusplant.domains.post.usecase.record.PostDetailReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostQueryRepository {

    List<PostSummaryReadModel> findByCategoryWithCursor(
            @Nullable PrimaryCategoryId primaryCategoryId, @Nullable List<SecondaryCategoryId> secondaryCategoryIds,
            UUID currentMemberUuid, @Nullable PostId cursorPostId, int size);

    Optional<PostDetailReadModel> findPostDetailByPostId(PostId postId, UUID currentMemberUuid);

    Optional<PostDetailDataReadModel> findPostDetailDataByPostId(PostId postId);
}
