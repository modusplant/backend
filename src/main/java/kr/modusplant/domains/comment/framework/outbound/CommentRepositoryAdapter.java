package kr.modusplant.domains.comment.framework.outbound;

import kr.modusplant.domains.comment.domain.aggregate.Comment;
import kr.modusplant.domains.comment.domain.exception.enums.CommentErrorCode;
import kr.modusplant.domains.comment.domain.vo.CommentContent;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;
import kr.modusplant.domains.comment.framework.outbound.jooq.repository.CommentJooqRepository;
import kr.modusplant.domains.comment.framework.outbound.jpa.compositekey.CommentCompositeKey;
import kr.modusplant.domains.comment.framework.outbound.jpa.entity.CommentEntity;
import kr.modusplant.domains.comment.framework.outbound.jpa.mapper.supers.CommentJpaMapper;
import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCommandRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CommentRepositoryAdapter implements CommentCommandRepository {
    private final MemberJpaRepository memberRepository;
    private final PostJpaRepository postRepository;
    private final CommentJpaRepository commentRepository;
    private final CommentJooqRepository commentJooqRepository;
    private final CommentJpaMapper mapper;

    @Override
    public void save(Comment comment) {
        MemberEntity commentAuthorEntity = memberRepository.findByUuid(comment.getCommentAuthorId().getValue())
                .orElseThrow(() -> new NotFoundEntityException(CommentErrorCode.NOT_FOUND_COMMENT_AUTHOR, "commentAuthor"));
        PostEntity commentPostEntity = postRepository.findByUlid(comment.getParentPostId().getValue())
                .orElseThrow(() -> new NotFoundEntityException(CommentErrorCode.NOT_FOUND_PARENT_POST, "parentPost"));
        CommentEntity commentEntity = mapper.toCommCommentEntity(comment, commentAuthorEntity, commentPostEntity);
        commentRepository.save(commentEntity);
    }

    @Override
    public void updateContent(ParentPostId parentPostId, CommentPath path, CommentContent content) {
        CommentCompositeKey id = CommentCompositeKey.builder()
                .post(parentPostId.getValue())
                .path(path.getValue())
                .build();
        CommentEntity comment = commentRepository.findById(id)
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_COMMENT, TableName.COMM_COMMENT));
        comment.updateContent(content.getValue());
        comment.updateEditedAt();
        commentRepository.save(comment);
    }

    @Override
    public void deleteCommentByAbuseReport(ParentPostId parentPostId, CommentPath path) {
        CommentCompositeKey id = CommentCompositeKey.builder()
                .post(parentPostId.getValue())
                .path(path.getValue())
                .build();
        Optional<CommentEntity> comment = commentRepository.findById(id);
        if (comment.isPresent()) {
            CommentEntity actualComment = comment.get();
            actualComment.markAsDeletedByAbuseReport();
            actualComment.markAsNotChosen();
            commentRepository.save(actualComment);
        }
    }

    @Override
    public void deleteCommentByAuthor(ParentPostId parentPostId, CommentPath path) {
        CommentCompositeKey id = CommentCompositeKey.builder()
                .post(parentPostId.getValue())
                .path(path.getValue())
                .build();
        Optional<CommentEntity> comment = commentRepository.findById(id);
        if (comment.isPresent()) {
            CommentEntity actualComment = comment.get();
            actualComment.markAsDeletedSoftly();
            commentRepository.save(actualComment);
        }
    }

    @Override
    public void deleteCommentsByPost(ParentPostId parentPostId) {
        commentJooqRepository.markCommentsAsDeletedSoftlyByPostUlid(parentPostId.getValue());
    }

    @Override
    public void restoreComment(ParentPostId parentPostId, CommentPath path) {
        CommentCompositeKey id = CommentCompositeKey.builder()
                .post(parentPostId.getValue())
                .path(path.getValue())
                .build();
        Optional<CommentEntity> comment = commentRepository.findById(id);
        if (comment.isPresent()) {
            CommentEntity actualComment = comment.get();
            actualComment.markAsNotDeletedByAbuseReport();
            commentRepository.save(actualComment);
        }
    }
}
