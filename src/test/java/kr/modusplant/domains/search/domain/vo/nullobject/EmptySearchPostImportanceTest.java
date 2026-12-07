package kr.modusplant.domains.search.domain.vo.nullobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearchPostImportanceTestUtils.testEmptySearchPostImportance;
import static org.junit.jupiter.api.Assertions.*;

class EmptySearchPostImportanceTest {

    @Test
    @DisplayName("create 호출 시 같은 싱글턴 인스턴스 반환")
    void testCreate_givenNothing_willReturnEmptySearchPostImportance() {
        assertSame(testEmptySearchPostImportance, EmptySearchPostImportance.create());
    }

    @Test
    @DisplayName("getValue 호출 시 0 반환")
    void testGetValue_givenNothing_willReturnZero() {
        assertEquals(0, testEmptySearchPostImportance.getValue());
    }

    @Test
    @DisplayName("isEmpty 호출 시 true 반환")
    void testIsEmpty_givenNothing_willReturnTrue() {
        assertTrue(testEmptySearchPostImportance.isEmpty());
    }
}