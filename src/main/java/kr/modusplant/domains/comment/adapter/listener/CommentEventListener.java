package kr.modusplant.domains.comment.adapter.listener;

import kr.modusplant.domains.comment.domain.event.CommentRegisterRollbackEvent;
import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCacheRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class CommentEventListener {
    private final CommentCacheRepository cacheRepository;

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
