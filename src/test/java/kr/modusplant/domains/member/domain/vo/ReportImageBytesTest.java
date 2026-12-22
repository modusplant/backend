package kr.modusplant.domains.member.domain.vo;

import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_IMAGE_BYTES_1;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static kr.modusplant.domains.member.common.util.domain.vo.ReportImageBytesTestUtils.testReportImageBytes1;
import static kr.modusplant.domains.member.common.util.domain.vo.nullobject.EmptyReportImageBytesTestUtils.testEmptyReportImageBytes;
import static kr.modusplant.shared.library.jackson.JacksonConfig.objectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ReportImageBytesTest {
    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(objectMapper());

    @Test
    @DisplayName("create으로 회원 프로필 이미지 바이트 반환")
    void testCreate_givenValidValue_willReturnReportImageBytes() {
        assertThat(ReportImageBytes.create(TEST_REPORT_IMAGE_BYTES_1)).isEqualTo(ReportImageBytes.create(TEST_REPORT_IMAGE_BYTES_1));
    }

    @Test
    @DisplayName("null로 create을 호출하여 비어 있는 회원 프로필 이미지 바이트 반환")
    void testCreate_givenNull_willReturnNullReportImageBytes() {
        assertThat(ReportImageBytes.create(null)).isEqualTo(testEmptyReportImageBytes);
    }

    @Test
    @DisplayName("같은 객체에 대한 equals 호출")
    void testEquals_givenSameObject_willReturnTrue() {
        //noinspection EqualsWithItself
        assertEquals(testReportImageBytes1, testReportImageBytes1);
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스에 대한 equals 호출")
    void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
        //noinspection AssertBetweenInconvertibleTypes
        assertNotEquals(testReportImageBytes1, testMemberId);
    }

    @Test
    @DisplayName("다른 프로퍼티를 갖는 인스턴스에 대한 equals 호출")
    void testEquals_givenObjectContainingDifferentProperty_willReturnFalse() {
        assertNotEquals(testReportImageBytes1, ReportImageBytes.create((Arrays.toString(TEST_REPORT_IMAGE_BYTES_1) + "Test").getBytes()));
    }

    @Test
    @DisplayName("같은 객체에 대한 hashcode 동일성 보장")
    void testHashCode_givenSameObject_willReturnSameHashCode() {
        assertEquals(testReportImageBytes1.hashCode(), testReportImageBytes1.hashCode());
    }
}