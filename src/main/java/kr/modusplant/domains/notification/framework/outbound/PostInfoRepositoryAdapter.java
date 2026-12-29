package kr.modusplant.domains.notification.framework.outbound;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.notification.domain.vo.PostId;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.port.repository.PostInfoRepository;
import kr.modusplant.domains.notification.usecase.record.NotificationPreview;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PostInfoRepositoryAdapter implements PostInfoRepository {
    private final PostJpaRepository postJpaRepository;

    @Override
    public NotificationPreview getNotificationPreviewByPostId(PostId postId) {
        PostEntity postEntity = postJpaRepository.findByUlid(postId.getValue())
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_POST, TableName.COMM_POST));
        MemberEntity memberEntity = postEntity.getAuthMember();
        UUID authorUuid = memberEntity != null ? memberEntity.getUuid() : null;
        return new NotificationPreview(authorUuid, postEntity.getTitle());
    }

    @Override
    public Optional<RecipientId> getAuthorIdByPostId(PostId postId) {
        PostEntity postEntity = postJpaRepository.findByUlid(postId.getValue())
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_POST, TableName.COMM_POST));
        return Optional.ofNullable(postEntity.getAuthMember())
                .map(MemberEntity::getUuid)
                .map(RecipientId::fromUuid);
    }
}
