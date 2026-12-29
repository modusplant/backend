package kr.modusplant.domains.post.framework.outbound.scheduler;

import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.domains.post.framework.outbound.redis.PostViewCountRedisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class PostViewCountBackUpScheduler {
    private final PostViewCountRedisRepository postViewCountRedisRepository;
    private final PostJpaRepository postJpaRepository;


    @Transactional
    @Scheduled(fixedRateString = "${scheduler.sync-interval-ms}")
    public void syncRedisViewCountToDatabase() {
        Map<PostId, Long> viewCounts = postViewCountRedisRepository.findAll();

        for (Map.Entry<PostId, Long> entry : viewCounts.entrySet()) {
            String ulid = entry.getKey().getValue();
            Long count = entry.getValue();
            postJpaRepository.updateViewCount(ulid,count);
        }
    }
}
