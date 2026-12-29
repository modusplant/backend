package kr.modusplant.domains.search.framework.outbound.redis;

import kr.modusplant.domains.search.domain.vo.SearchKeyword;
import kr.modusplant.domains.search.domain.vo.SearcherId;
import kr.modusplant.domains.search.usecase.port.repository.SearchPostHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static kr.modusplant.shared.library.redis.RedisUtils.generateRedisKeyWithEqualCase;

@Repository
@RequiredArgsConstructor
public class SearchPostHistoryRedisRepository implements SearchPostHistoryRepository {
    private static final int MAX_HISTORY = 20;
    private static final long TTL_DAYS = 30;
    private static final String MEMBER_SEARCH_HISTORY_PREFIX = "searchHistory:member:";    // 회원 검색 기록 key prefix

    private final StringRedisTemplate stringRedisTemplate;

    public void saveSearchKeyword(SearchKeyword searchKeyword, SearcherId searcherId) {
        String keyword = searchKeyword.getValue();
        UUID memberUuid = searcherId.getValue();
        if (memberUuid == null) {
            return;
        }

        double score = System.currentTimeMillis();
        String key = generatedKey(memberUuid);
        ZSetOperations<String, String> zSet = stringRedisTemplate.opsForZSet();

        // 동일 검색어 있으면 score(시간)만 갱신됨
        zSet.add(key, keyword.trim(), score);

        // 20개 초과 시 가장 오래된 항목 제거
        Long size = zSet.zCard(key);
        if (size != null && size > MAX_HISTORY) {
            zSet.removeRange(key, 0, size - MAX_HISTORY - 1);
        }

        // TTL 30일 갱신
        stringRedisTemplate.expire(key, TTL_DAYS, TimeUnit.DAYS);
    }

    public List<SearchKeyword> getSearchHistory(SearcherId searcherId, int size) {
        String key = generatedKey(searcherId.getValue());
        double expiredScore = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(TTL_DAYS);
        ZSetOperations<String, String> zSet = stringRedisTemplate.opsForZSet();

        // 30일 지난 검색어 제거
        zSet.removeRangeByScore(key, 0, expiredScore);

        // 최신순으로 반환
        Set<String> keywords = zSet.reverseRange(key, 0, size-1);
        return keywords != null ? keywords.stream().map(SearchKeyword::create).toList() : Collections.emptyList();
    }

    public void removeSearchKeyword(SearchKeyword searchKeyword, SearcherId searcherId) {
        String keyword = searchKeyword.getValue();
        if (!StringUtils.hasText(keyword)) {
            return;
        }
        String key = generatedKey(searcherId.getValue());
        stringRedisTemplate.opsForZSet().remove(key, keyword);
    }

    public void removeAllSearchHistory(SearcherId searcherId) {
        String key = generatedKey(searcherId.getValue());
        stringRedisTemplate.delete(key);
    }

    private String generatedKey(UUID memberUuid) {
        return generateRedisKeyWithEqualCase(MEMBER_SEARCH_HISTORY_PREFIX, memberUuid);
    }

}
