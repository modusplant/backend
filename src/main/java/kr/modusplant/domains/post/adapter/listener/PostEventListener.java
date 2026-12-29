package kr.modusplant.domains.post.adapter.listener;

import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;
import kr.modusplant.domains.post.domain.event.PostDeleteEvent;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.usecase.port.repository.PostRecentlyViewRepository;
import kr.modusplant.domains.post.usecase.port.repository.PostViewCountRepository;
import kr.modusplant.domains.post.usecase.port.repository.PostViewLockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

import static kr.modusplant.shared.constant.AsyncExecutorName.POST_DOMAIN_EXECUTOR;

@Component
@RequiredArgsConstructor
@Slf4j
public class PostEventListener {
    private final PostRecentlyViewRepository postRecentlyViewRepository;
    private final PostViewCountRepository postViewCountRepository;
    private final PostViewLockRepository postViewLockRepository;

    @Async(POST_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeRecentlyViewedMember(MemberWithdrawEvent event) {
        try {
            postRecentlyViewRepository.removeMemberFromAllPostView(event.getMemberId());
        } catch (Exception e) {
            log.error("[Post Domain] 회원의 최근 본 게시글 기록 제거 실패 - memberId = {}", event.getMemberId(), e);
        }
    }

    @Async(POST_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeRecentlyViewedPost(PostDeleteEvent event) {
        PostId postId = PostId.create(event.getPostUlid());
        try {
            postRecentlyViewRepository.removePostsFromAllPostView(List.of(postId));
        } catch (Exception e) {
            log.error("[Post Domain] 삭제된 게시글의 최근 본 게시글 기록 제거 실패 - postUlid = {}", event.getPostUlid(), e);
        }
        try {
            postViewCountRepository.remove(postId);
        } catch (Exception e) {
            log.error("[Post Domain] 삭제된 게시글의 조회수 캐시 제거 실패 - postUlid = {}", event.getPostUlid(), e);
        }
        try {
            postViewLockRepository.removeAllByPostId(postId);
        } catch (Exception e) {
            log.error("[Post Domain] 삭제된 게시글의 조회수 잠금 제거 실패 - postUlid = {}", event.getPostUlid(), e);
        }
    }
}
