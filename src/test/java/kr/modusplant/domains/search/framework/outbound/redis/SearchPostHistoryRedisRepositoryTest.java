package kr.modusplant.domains.search.framework.outbound.redis;

import kr.modusplant.domains.search.domain.vo.SearchKeyword;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.search.common.constant.SearchIntegerConstant.TEST_SEARCH_POST_SIZE;
import static kr.modusplant.domains.search.common.constant.SearchStringConstant.TEST_SEARCH_KEYWORD;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchKeywordTestUtils.testSearchKeyword;
import static kr.modusplant.domains.search.common.util.domain.vo.SearcherIdTestUtils.testSearcherId;
import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearcherIdTestUtils.testEmptySearcherId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SearchPostHistoryRedisRepositoryTest {
    private final StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final ZSetOperations<String, String> zSetOperations = Mockito.mock(ZSetOperations.class);

    private final SearchPostHistoryRedisRepository postSearchHistoryRedisRepository =
            new SearchPostHistoryRedisRepository(stringRedisTemplate);

    private static final String KEY_FORMAT = "searchHistory:member:%s";
    private static final int MAX_HISTORY = 20;
    private static final long TTL_DAYS = 30;

    @Test
    @DisplayName("검색어를 저장하고 TTL 설정")
    void testSaveSearchKeyword_givenSearcherIdAndKeyword_willSaveKeyword() {
        // given
        long beforeTime = System.currentTimeMillis() / 1000;
        String key = String.format(KEY_FORMAT, MEMBER_BASIC_USER_UUID);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);

        // when
        postSearchHistoryRedisRepository.saveSearchKeyword(testSearchKeyword, testSearcherId);

        // then
        verify(zSetOperations).add(
                eq(key),
                eq(TEST_SEARCH_KEYWORD),
                doubleThat(score -> score >= beforeTime)
        );
        verify(stringRedisTemplate).expire(key,TTL_DAYS, TimeUnit.DAYS);
    }

    @Test
    @DisplayName("검색어 개수가 최대를 넘었을 때, 가장 오래된 검색어를 삭제한 후 검색어를 저장하고 TTL 설정")
    void testSaveSearchKeyword_givenSearcherIdAndKeyword_willSaveKeywordAndDeleteOldestKeyword() {
        // given
        String key = String.format(KEY_FORMAT,MEMBER_BASIC_USER_UUID);
        long currentSize = MAX_HISTORY + 1L;
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.zCard(key)).willReturn(currentSize);

        // when
        postSearchHistoryRedisRepository.saveSearchKeyword(testSearchKeyword, testSearcherId);

        // then
        verify(zSetOperations).removeRange(key, 0, 0);
        verify(stringRedisTemplate).expire(key, TTL_DAYS, TimeUnit.DAYS);
    }

    @Test
    @DisplayName("회원 ID가 비어 있으면 기록하지 않는다")
    void testSaveSearchKeyword_givenEmptySearcherId_willNotSaveKeyword() {
        // when
        postSearchHistoryRedisRepository.saveSearchKeyword(testSearchKeyword, testEmptySearcherId);

        // then
        verify(zSetOperations, never()).add(anyString(), anyString(), anyDouble());
        verify(stringRedisTemplate,never()).expire(anyString(),anyLong(),any(TimeUnit.class));
    }

    @Test
    @DisplayName("검색 기록 조회 시 30일 지난 검색어를 제거하고 최신순으로 반환한다")
    void testGetSearchHistory_givenSearcherIdAndSize_willRemoveExpiredAndReturnKeywords() {
        // given
        String key = String.format(KEY_FORMAT, MEMBER_BASIC_USER_UUID);
        Set<String> keywords = new LinkedHashSet<>(List.of("식물", "벌레", "화분"));

        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.reverseRange(key, 0, TEST_SEARCH_POST_SIZE - 1)).willReturn(keywords);

        // when
        List<SearchKeyword> result = postSearchHistoryRedisRepository.getSearchHistory(
                testSearcherId, TEST_SEARCH_POST_SIZE);

        // then
        verify(zSetOperations).removeRangeByScore(
                eq(key),
                eq(0.0),
                doubleThat(score -> score <= System.currentTimeMillis())
        );
        verify(zSetOperations).reverseRange(key, 0, TEST_SEARCH_POST_SIZE - 1);
        assertThat(result).containsExactly(
                SearchKeyword.create("식물"), SearchKeyword.create("벌레"), SearchKeyword.create("화분"));
    }


    @Test
    @DisplayName("검색어로 검색 기록을 단건 삭제한다")
    void testRemoveSearchKeyword_givenSearcherIdAndKeyword_willRemoveKeyword() {
        // given
        String key = String.format(KEY_FORMAT, MEMBER_BASIC_USER_UUID);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);

        // when
        postSearchHistoryRedisRepository.removeSearchKeyword(testSearchKeyword, testSearcherId);

        // then
        verify(zSetOperations).remove(key, TEST_SEARCH_KEYWORD);
    }

    @Test
    @DisplayName("전체 검색 기록을 삭제한다")
    void testRemoveAllSearchHistory_givenSearcherId_willRemoveHistory() {
        // given
        String key = String.format(KEY_FORMAT, MEMBER_BASIC_USER_UUID);

        // when
        postSearchHistoryRedisRepository.removeAllSearchHistory(testSearcherId);

        // then
        verify(stringRedisTemplate).delete(key);
    }
}
