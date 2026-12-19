package kr.modusplant.infrastructure.prohibitedword.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProhibitedWordInspectionAndMaskingResultTest {
    @Test
    @DisplayName("마스크 문자가 있는 텍스트로 isMaskCharacterPresent 호출 시 true 반환")
    void testIsMaskCharacterPresent_givenTextWithMaskCharacter_willReturnTrue() {
        assertThat(new ProhibitedWordInspectionAndMaskingResult("** 제목", List.of()).isMaskCharacterPresent()).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "제목")
    @DisplayName("마스크 문자가 없는 텍스트로 isMaskCharacterPresent 호출 시 false 반환")
    void testIsMaskCharacterPresent_givenTextWithoutMaskCharacter_willReturnFalse(String text) {
        assertThat(new ProhibitedWordInspectionAndMaskingResult(text, List.of()).isMaskCharacterPresent()).isFalse();
    }
}
