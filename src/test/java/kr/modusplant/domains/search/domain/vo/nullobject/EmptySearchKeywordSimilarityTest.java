package kr.modusplant.domains.search.domain.vo.nullobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearchKeywordSimilarityTestUtils.testEmptySearchKeywordSimilarity;
import static org.junit.jupiter.api.Assertions.*;

class EmptySearchKeywordSimilarityTest {

    @Test
    @DisplayName("create 호출 시 같은 싱글턴 인스턴스 반환")
    void testCreate_givenNothing_willReturnEmptySearchKeywordSimilarity() {
        assertSame(testEmptySearchKeywordSimilarity, EmptySearchKeywordSimilarity.create());
    }

    @Test
    @DisplayName("getValue 호출 시 -1.0 반환")
    void testGetValue_givenNothing_willReturnNegativeOne() {
        assertEquals(-1.0, testEmptySearchKeywordSimilarity.getValue());
    }

    @Test
    @DisplayName("isEmpty 호출 시 true 반환")
    void testIsEmpty_givenNothing_willReturnTrue() {
        assertTrue(testEmptySearchKeywordSimilarity.isEmpty());
    }
}