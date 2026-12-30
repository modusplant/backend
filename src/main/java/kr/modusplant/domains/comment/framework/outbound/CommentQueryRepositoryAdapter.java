package kr.modusplant.domains.comment.framework.outbound;

import jakarta.annotation.Nullable;
import kr.modusplant.domains.comment.domain.vo.*;
import kr.modusplant.domains.comment.framework.outbound.jooq.repository.CommentQueryJooqRepository;
import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.comment.usecase.model.CommentOfAuthorReadModel;
import kr.modusplant.domains.comment.usecase.model.CommentOfPostReadModel;
import kr.modusplant.domains.comment.usecase.port.repository.CommentQueryRepository;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_COMMENT;

@Repository
@RequiredArgsConstructor
public class CommentQueryRepositoryAdapter implements CommentQueryRepository {
    private final CommentJpaRepository commentJpaRepository;
    private final CommentQueryJooqRepository commentQueryJooqRepository;

    @Override
    public List<CommentOfPostReadModel> findByPost(ParentPostId parentPostId, CommentViewerId commentViewerId) {
        return commentQueryJooqRepository.findByPost(parentPostId.getValue(), commentViewerId.getValue());
    }

    @Override
    public List<CommentOfPostReadModel> findByPost(
            ParentPostId parentPostId, @Nullable CommentPath lastPath, CommentPageSize pageSize, CommentViewerId commentViewerId) {
        return commentQueryJooqRepository.findByPost(
                parentPostId.getValue(), lastPath == null ? null : lastPath.getValue(),
                pageSize.getValue(), commentViewerId.getValue());
    }

    @Override
    public PageImpl<CommentOfAuthorReadModel> findByAuthor(CommentAuthorId commentAuthorId, Pageable pageable) {
        return commentQueryJooqRepository.findByAuthor(commentAuthorId.getValue(), pageable);
    }

    @Override
    public Optional<LocalDateTime> findLatestUpdatedAtByPost(ParentPostId parentPostId) {
        return commentQueryJooqRepository.findLatestUpdatedAtByPost(parentPostId.getValue());
    }

    @Override
    public Optional<LocalDateTime> findLatestUpdatedAtByAuthor(CommentAuthorId commentAuthorId) {
        return commentQueryJooqRepository.findLatestUpdatedAtByAuthor(commentAuthorId.getValue());
    }

    @Override
    public Optional<LocalDateTime> findLatestAuthorWithdrawnAtByPost(ParentPostId parentPostId) {
        return commentQueryJooqRepository.findLatestAuthorWithdrawnAtByPost(parentPostId.getValue());
    }

    @Override
    public int findMaximumSiblingPathOrder(ParentPostId parentPostId, CommentPath path) {
        return commentQueryJooqRepository.findMaximumSiblingPathOrder(parentPostId.getValue(), path.getValue());
    }

    @Override
    public boolean isCommentExists(ParentPostId parentPostId, CommentPath path) {
        return commentJpaRepository.existsByPostUlidAndPath(parentPostId.getValue(), path.getValue());
    }

    @Override
    public boolean isCommentDeleted(ParentPostId parentPostId, CommentPath path) {
        return commentJpaRepository.findByPostUlidAndPath(parentPostId.getValue(), path.getValue())
                .orElseThrow(() -> new NotFoundEntityException(NOT_FOUND_COMMENT, "comment"))
                .isDeleted();
    }

    @Override
    public boolean isCommentAuthorWithdrawn(ParentPostId parentPostId, CommentPath path) {
        return commentQueryJooqRepository.isCommentAuthorWithdrawn(parentPostId.getValue(), path.getValue());
    }

    @Override
    public boolean isCommentWrittenByAuthor(ParentPostId parentPostId, CommentPath path, CommentAuthorId commentAuthorId) {
        return commentJpaRepository.existsByPostUlidAndPathAndAuthMemberUuid(
                parentPostId.getValue(), path.getValue(), commentAuthorId.getValue());
    }
}
