package kr.modusplant.domains.notification.framework.outbound;

import kr.modusplant.domains.comment.framework.outbound.jpa.entity.CommentEntity;
import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.notification.domain.vo.CommentPath;
import kr.modusplant.domains.notification.domain.vo.PostId;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.port.repository.CommentInfoRepository;
import kr.modusplant.domains.notification.usecase.record.NotificationPreview;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class CommentInfoRepositoryAdapter implements CommentInfoRepository {
    private final CommentJpaRepository commentJpaRepository;

    @Override
    public Optional<RecipientId> getAuthorIdByPostIdAndCommentPath(PostId postId, CommentPath commentPath) {
        CommentEntity commentEntity = commentJpaRepository.findByPostUlidAndPath(postId.getValue(), commentPath.getPath())
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_COMMENT, TableName.COMM_COMMENT));
        return Optional.ofNullable(commentEntity.getAuthMember())
                .map(MemberEntity::getUuid)
                .map(RecipientId::fromUuid);
    }

    @Override
    public NotificationPreview getNotificationPreviewByPostIdAndCommentPath(PostId postId, CommentPath commentPath) {
        CommentEntity commentEntity = commentJpaRepository.findByPostUlidAndPath(postId.getValue(), commentPath.getPath())
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_COMMENT, TableName.COMM_COMMENT));
        MemberEntity memberEntity = commentEntity.getAuthMember();
        UUID authorUuid = memberEntity != null ? memberEntity.getUuid() : null;
        return new NotificationPreview(authorUuid, commentEntity.getContent());
    }
}
