package kr.modusplant.domains.member.framework.outbound;

import kr.modusplant.domains.comment.framework.outbound.jpa.entity.CommentEntity;
import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentId;
import kr.modusplant.domains.member.domain.vo.MemberId;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.CommentLikeEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.CommentLikeJpaRepository;
import kr.modusplant.domains.member.usecase.port.repository.ActivitySubjectCommentRepository;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_COMMENT;

@Repository
@RequiredArgsConstructor
public class ActivitySubjectCommentRepositoryAdapter implements ActivitySubjectCommentRepository {
    private final CommentJpaRepository commentJpaRepository;
    private final CommentLikeJpaRepository commentLikeJpaRepository;

    @Override
    public boolean isIdExist(ActivitySubjectCommentId activitySubjectPostId) {
        return commentJpaRepository.existsByPostUlidAndPath(
                activitySubjectPostId.getActivitySubjectPostId().getValue(), activitySubjectPostId.getActivitySubjectCommentPath().getValue());
    }

    @Override
    public boolean isLiked(MemberId memberId, ActivitySubjectCommentId activitySubjectPostId) {
        return commentLikeJpaRepository.existsByPostIdAndPathAndMemberId(
                activitySubjectPostId.getActivitySubjectPostId().getValue(),
                activitySubjectPostId.getActivitySubjectCommentPath().getValue(), memberId.getValue());
    }

    @Override
    public boolean isUnliked(MemberId memberId, ActivitySubjectCommentId activitySubjectPostId) {
        return !commentLikeJpaRepository.existsByPostIdAndPathAndMemberId(
                activitySubjectPostId.getActivitySubjectPostId().getValue(),
                activitySubjectPostId.getActivitySubjectCommentPath().getValue(), memberId.getValue());
    }

    @Override
    public boolean isDeleted(ActivitySubjectCommentId activitySubjectCommentId) {
        CommentEntity comment = commentJpaRepository.findByPostUlidAndPath(
                activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                activitySubjectCommentId.getActivitySubjectCommentPath().getValue())
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_COMMENT, "comment"));
        return comment.getIsDeletedSoftly() || comment.getIsDeletedByAbuseReport();
    }

    @Override
    public boolean isWrittenByMember(MemberId memberId, ActivitySubjectCommentId activitySubjectCommentId) {
        return commentJpaRepository.findByPostUlidAndPath(
                        activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                        activitySubjectCommentId.getActivitySubjectCommentPath().getValue())
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_COMMENT, "comment"))
                .getAuthMember().getUuid().equals(memberId.getValue());
    }

    @Override
    public boolean isAuthorWithdrawn(ActivitySubjectCommentId activitySubjectCommentId) {
        return commentJpaRepository.findByPostUlidAndPath(
                        activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                        activitySubjectCommentId.getActivitySubjectCommentPath().getValue())
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_COMMENT, "comment"))
                .getAuthMember().getIsWithdrawn();
    }

    @Override
    public void like(MemberId memberId, ActivitySubjectCommentId activitySubjectCommentId) {
        String postId = activitySubjectCommentId.getActivitySubjectPostId().getValue();
        String path = activitySubjectCommentId.getActivitySubjectCommentPath().getValue();

        commentLikeJpaRepository.save(CommentLikeEntity.of(postId, path, memberId.getValue()));
        commentJpaRepository.findByPostUlidAndPath(postId, path)
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_COMMENT, "comment"))
                .increaseLikeCount();
    }

    @Override
    public void unlike(MemberId memberId, ActivitySubjectCommentId activitySubjectCommentId) {
        String postId = activitySubjectCommentId.getActivitySubjectPostId().getValue();
        String path = activitySubjectCommentId.getActivitySubjectCommentPath().getValue();

        commentLikeJpaRepository.delete(CommentLikeEntity.of(postId, path, memberId.getValue()));
        commentJpaRepository.findByPostUlidAndPath(postId, path)
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_COMMENT, "comment"))
                .decreaseLikeCount();
    }

    @Override
    public void choose(ActivitySubjectCommentId activitySubjectCommentId) {
        commentJpaRepository.findByPostUlidAndPath(
                activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                activitySubjectCommentId.getActivitySubjectCommentPath().getValue())
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_COMMENT, "comment"))
                .markAsChosen();
    }
}
