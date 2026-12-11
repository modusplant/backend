package kr.modusplant.domains.post.adapter.listener;

import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;
import kr.modusplant.domains.member.domain.event.MemberWithdrawPublishedPostBatchEvent;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.usecase.port.repository.PostRecentlyViewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Arrays;

import static kr.modusplant.shared.constant.AsyncExecutorName.POST_DOMAIN_EXECUTOR;
import static kr.modusplant.shared.constant.AsyncExecutorName.REDIS_EXECUTOR;

@Component
@RequiredArgsConstructor
@Slf4j
public class PostEventListener {
    private final PostRecentlyViewRepository postRecentlyViewRepository;

    @Async(POST_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeRecentlyViewedMemberRecords(MemberWithdrawEvent event) {
        try {
            postRecentlyViewRepository.removeMemberFromAllPostView(event.getMemberId());
        } catch (Exception e) {
            log.error("[Post Domain] 회원의 최근 본 게시글 기록 제거 실패 - memberId = {}", event.getMemberId(), e);
        }
    }

    @Async(POST_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeRecentlyViewedPostRecords(MemberWithdrawPublishedPostBatchEvent event) {
        try {
            postRecentlyViewRepository.removePostsFromAllViewers(
                    Arrays.stream(event.getPublishedPostUlids()).map(PostId::create).toList());
        } catch (Exception e) {
            log.error("[Post Domain] 최근 본 게시글 기록 제거 실패 - postUlidCount = {}",
                    event.getPublishedPostUlids().length, e);
        }
    }
}
