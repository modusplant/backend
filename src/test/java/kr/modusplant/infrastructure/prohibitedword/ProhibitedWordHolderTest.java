package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordHolderTestUtils;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordInspectionAndMaskingResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LIGHT;
import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LINE_INITIAL;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordMatchTestUtils.testProhibitedWordMatch;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordTestUtils.testMildProhibitedWord;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordTestUtils.testProhibitedWord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class ProhibitedWordHolderTest {
    private final ProhibitedWordHolder prohibitedWordHolder = ProhibitedWordHolderTestUtils.createProhibitedWordHolder();
    private final ProhibitedWordEngine prohibitedWordEngine = mock(ProhibitedWordEngine.class);
    private final ProhibitedWordHolder engineMockedHolder = new ProhibitedWordHolder(
            prohibitedWordEngine, mock(ProhibitedWordAnalyzer.class));

    @Test
    @DisplayName("구분 문자가 끼어든 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenProhibitedWordWithSeparator_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord("시.발");

        // then
        assertThat(result).isEqualTo("**");
    }

    @Test
    @DisplayName("공백이 끼어든 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenProhibitedWordWithWhitespace_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord("시 발");

        // then
        assertThat(result).isEqualTo("**");
    }

    @Test
    @DisplayName("떨어진 두 금지된 말 포함 문자열로 문자열 반환")
    void testMaskProhibitedWord_givenSeparateProhibitedWords_willReturnString() {
        // given & when
        String result = prohibitedWordHolder.maskProhibitedWord("시발 바보");

        // then
        assertThat(result).isEqualTo("** **");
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
    @DisplayName("한 글자 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenOneCharacterKeyword_willReturnString() {
        // given
        String text = "아 씹 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "씹", LIGHT, 2, 3)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("아 * 네");
    }

    @Test
    @DisplayName("한 코드 포인트의 이모지 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenOneCodePointEmojiKeyword_willReturnString() {
        // given
        String text = "🖕 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "🖕", LIGHT, 0, 2)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("* 네");
    }

    @Test
    @DisplayName("세 글자 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenThreeCharacterKeyword_willReturnString() {
        // given
        String text = "개새끼 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "개새끼", LIGHT, 0, 3)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("*** 네");
    }

    @Test
    @DisplayName("네 글자 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenFourCharacterKeyword_willReturnString() {
        // given
        String text = "dick 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "dick", LIGHT, 0, 4)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("*** 네");
    }

    @Test
    @DisplayName("겹친 두 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenOverlappingKeywords_willReturnString() {
        // given
        String text = "가나다 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "가나", LIGHT, 0, 2),
                new ProhibitedWordMatch(testMildProhibitedWord, "나다", LIGHT, 1, 3)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("*** 네");
    }

    @Test
    @DisplayName("글자 수 합계가 원문 구간보다 긴 겹친 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenOverlappingKeywordsLongerThanSpan_willReturnString() {
        // given
        String text = "시발 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testMildProhibitedWord, "시", LIGHT, 0, 1)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("** 네");
    }

    @Test
    @DisplayName("겹친 이모지 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenOverlappingEmojiKeywords_willReturnString() {
        // given
        String text = "🖕🖕 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "🖕🖕", LIGHT, 0, 4),
                new ProhibitedWordMatch(testMildProhibitedWord, "🖕", LIGHT, 0, 2),
                new ProhibitedWordMatch(testMildProhibitedWord, "🖕", LIGHT, 2, 4)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("** 네");
    }

    @Test
    @DisplayName("키워드보다 짧은 원문 구간으로 문자열 반환")
    void testMaskProhibitedWord_givenSpanShorterThanKeyword_willReturnString() {
        // given
        String text = "ﬀ 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "ff", LIGHT, 0, 1)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("* 네");
    }

    @Test
    @DisplayName("같은 위치의 중복 일치로 문자열 반환")
    void testMaskProhibitedWord_givenDuplicateOccurrences_willReturnString() {
        // given
        String text = "시.발 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 3),
                new ProhibitedWordMatch(testMildProhibitedWord, "시발", LIGHT, 0, 3)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("** 네");
    }

    @Test
    @DisplayName("행 첫 글자 일치와 겹친 키워드로 문자열 반환")
    void testMaskProhibitedWord_givenLineInitialMatchOverlappingKeyword_willReturnString() {
        // given
        String text = "시.발 네";
        given(prohibitedWordEngine.match(text)).willReturn(List.of(
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 3),
                new ProhibitedWordMatch(testMildProhibitedWord, "시", LINE_INITIAL, 0, 1)));

        // when
        String result = engineMockedHolder.maskProhibitedWord(text);

        // then
        assertThat(result).isEqualTo("** 네");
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
    @DisplayName("금지된 말 포함 문자열로 ProhibitedWordInspectionAndMaskingResult 반환")
    void testInspectAndMaskProhibitedWord_givenStringWithProhibitedWord_willReturnProhibitedWordInspectionAndMaskingResult() {
        // given & when
        ProhibitedWordInspectionAndMaskingResult result = prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 안녕");

        // then
        assertThat(result.maskedText()).isEqualTo("** 안녕");
        assertThat(result.matches()).hasSize(1);
        assertThat(result.matches().getFirst().keyword()).isEqualTo("시발");
    }

    @Test
    @DisplayName("빈 문자열로 ProhibitedWordInspectionAndMaskingResult 반환")
    void testInspectAndMaskProhibitedWord_givenBlankString_willReturnProhibitedWordInspectionAndMaskingResult() {
        // given & when
        ProhibitedWordInspectionAndMaskingResult result = prohibitedWordHolder.inspectAndMaskProhibitedWord(" ");

        // then
        assertThat(result.maskedText()).isEqualTo(" ");
        assertThat(result.matches()).isEmpty();
    }

    @Test
    @DisplayName("null로 ProhibitedWordInspectionAndMaskingResult 반환")
    void testInspectAndMaskProhibitedWord_givenNull_willReturnProhibitedWordInspectionAndMaskingResult() {
        // given & when
        ProhibitedWordInspectionAndMaskingResult result = prohibitedWordHolder.inspectAndMaskProhibitedWord(null);

        // then
        assertThat(result.maskedText()).isNull();
        assertThat(result.matches()).isEmpty();
    }

    @Test
    @DisplayName("일치로 ProhibitedWordAnalysisResult 반환")
    void testAnalyzeProhibitedWord_givenMatches_willReturnProhibitedWordAnalysisResult() {
        // given & when
        ProhibitedWordAnalysisResult result = prohibitedWordHolder.analyzeProhibitedWord(List.of(List.of(testProhibitedWordMatch)));

        // then
        assertThat(result.score()).isEqualTo(2);
        assertThat(result.isReportable()).isFalse();
    }
}
