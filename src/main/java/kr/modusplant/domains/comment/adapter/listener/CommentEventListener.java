package kr.modusplant.domains.comment.adapter.listener;

import kr.modusplant.domains.comment.domain.event.CommentRegisterRollbackEvent;
import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCacheRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCommandRepository;
import kr.modusplant.domains.post.domain.event.PostDeleteEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import static kr.modusplant.shared.constant.AsyncExecutorName.COMMENT_DOMAIN_EXECUTOR;

@Component
@RequiredArgsConstructor
@Slf4j
public class CommentEventListener {
    private final CommentCacheRepository cacheRepository;
    private final CommentCommandRepository commandRepository;

    @Async(COMMENT_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void deleteCommentsOfDeletedPost(PostDeleteEvent event) {
        try {
            commandRepository.deleteCommentsByPost(ParentPostId.create(event.getPostUlid()));
        } catch (Exception e) {
            log.error("[Comment Domain] 삭제된 게시글의 댓글 소프트 삭제 실패 - postUlid = {}", event.getPostUlid(), e);
        }
    }

    @Async(COMMENT_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeCommentCachesOfDeletedPost(PostDeleteEvent event) {
        try {
            cacheRepository.removeAllByPostId(ParentPostId.create(event.getPostUlid()));
        } catch (Exception e) {
            log.error("[Comment Domain] 삭제된 게시글의 댓글 캐시 제거 실패 - postUlid = {}", event.getPostUlid(), e);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void removeIdempotencyMarker(CommentRegisterRollbackEvent event) {
        try {
            cacheRepository.removeIdempotencyMarker(
                    ParentPostId.create(event.getPostUlid()),
                    CommentPath.create(event.getRequestedCommentPath()),
                    CommentAuthorId.fromUuid(event.getAuthorId()));
        } catch (Exception e) {
            log.error("[Comment Domain] 댓글 등록 멱등성 마커 제거 실패 - postUlid = {}, requestedCommentPath = {}, authorId = {}",
                    event.getPostUlid(), event.getRequestedCommentPath(), event.getAuthorId(), e);
        }
    }
}
