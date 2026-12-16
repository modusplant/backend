package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordHolderTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordMatchTestUtils.testProhibitedWordMatch;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ProhibitedWordHolderTest {
    private final ProhibitedWordHolder prohibitedWordHolder = ProhibitedWordHolderTestUtils.createProhibitedWordHolder();

    @Test
    @DisplayName("구분 문자가 끼어든 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenProhibitedWordWithSeparator_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord("시.발");

        // then
        assertThat(result).isEqualTo("***");
    }

    @Test
    @DisplayName("공백이 끼어든 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenProhibitedWordWithWhitespace_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord("시 발");

        // then
        assertThat(result).isEqualTo("***");
    }

    @Test
    @DisplayName("떨어진 두 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenSeparateProhibitedWords_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord("시발 바보");

        // then
        assertThat(result).isEqualTo("*** ***");
    }

    @Test
    @DisplayName("맞닿은 두 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenAdjacentProhibitedWords_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord("시발바보");

        // then
        assertThat(result).isEqualTo("***");
    }

    @Test
    @DisplayName("행 첫 글자의 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenProhibitedWordInLineInitials_willReturnString() {
        // given
        String text = "- 시원\n- 발코니";

        // when
        String result = prohibitedWordHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo(text);
    }

    @Test
    @DisplayName("빈 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenBlankString_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord(" ");

        // then
        assertThat(result).isEqualTo(" ");
    }

    @Test
    @DisplayName("null로 null 반환")
    void testMaskProhibitedWord_givenNull_willReturnNull() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("금지된 말 포함 문자열로 참 반환")
    void testContainsProhibitedWord_givenStringWithProhibitedWord_willReturnTrue() {
        // given & when
        boolean result = prohibitedWordHolder.containsProhibitedWord("너 시발");

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("금지된 말 미포함 문자열로 거짓 반환")
    void testContainsProhibitedWord_givenStringWithoutProhibitedWord_willReturnFalse() {
        // given & when
        boolean result = prohibitedWordHolder.containsProhibitedWord("안녕하세요");

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("금지된 말 포함 문자열로 ProhibitedWordInspection 반환")
    void testInspectProhibitedWord_givenStringWithProhibitedWord_willReturnProhibitedWordInspection() {
        // given & when
        ProhibitedWordInspection result = prohibitedWordHolder.inspectProhibitedWord("시발 안녕");

        // then
        assertThat(result.maskedText()).isEqualTo("*** 안녕");
        assertThat(result.matches()).hasSize(1);
        assertThat(result.matches().getFirst().keyword()).isEqualTo("시발");
    }

    @Test
    @DisplayName("빈 문자열로 ProhibitedWordInspection 반환")
    void testInspectProhibitedWord_givenBlankString_willReturnProhibitedWordInspection() {
        // given & when
        ProhibitedWordInspection result = prohibitedWordHolder.inspectProhibitedWord(" ");

        // then
        assertThat(result.maskedText()).isEqualTo(" ");
        assertThat(result.matches()).isEmpty();
    }

    @Test
    @DisplayName("null로 ProhibitedWordInspection 반환")
    void testInspectProhibitedWord_givenNull_willReturnProhibitedWordInspection() {
        // given & when
        ProhibitedWordInspection result = prohibitedWordHolder.inspectProhibitedWord(null);

        // then
        assertThat(result.maskedText()).isNull();
        assertThat(result.matches()).isEmpty();
    }

    @Test
    @DisplayName("비활성화된 설정으로 ProhibitedWordDetectionResult 반환")
    void testDetectProhibitedWord_givenDisabledProperties_willReturnProhibitedWordDetectionResult() {
        // given
        ProhibitedWordHolder disabledHolder = new ProhibitedWordHolder(
                mock(ProhibitedWordEngine.class), new ProhibitedWordAutoAbuseReportProperties(false, 3, 30));

        // when
        ProhibitedWordDetectionResult result = disabledHolder.detectProhibitedWord(List.of(testProhibitedWordMatch));

        // then
        assertThat(result).isSameAs(ProhibitedWordDetectionResult.DISABLED);
        assertThat(result.getDetectedAt()).isNull();
    }

    @Test
    @DisplayName("활성화된 설정으로 ProhibitedWordDetectionResult 반환")
    void testDetectProhibitedWord_givenEnabledProperties_willReturnProhibitedWordDetectionResult() {
        // given & when
        ProhibitedWordDetectionResult result = prohibitedWordHolder.detectProhibitedWord(List.of(testProhibitedWordMatch));

        // then
        assertThat(result.isDisabled()).isFalse();
        assertThat(result.getScore()).isEqualTo(2);
        assertThat(result.isReportable()).isFalse();
    }
}
