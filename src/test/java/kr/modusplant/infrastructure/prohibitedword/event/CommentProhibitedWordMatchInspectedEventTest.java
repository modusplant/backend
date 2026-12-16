package kr.modusplant.infrastructure.prohibitedword.event;

import kr.modusplant.shared.exception.EmptyValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordMatchTestUtils.testProhibitedWordMatch;
import static kr.modusplant.infrastructure.prohibitedword.common.util.event.CommentProhibitedWordMatchInspectedEventTestUtils.testCommentProhibitedWordMatchInspectedEvent;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommentProhibitedWordMatchInspectedEventTest {
    @Test
    @DisplayName("유효한 파라미터로 CommentProhibitedWordMatchInspectedEvent 반환")
    void testCreate_givenValidParameters_willReturnCommentProhibitedWordMatchInspectedEvent() {
        assertThat(testCommentProhibitedWordMatchInspectedEvent.getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(testCommentProhibitedWordMatchInspectedEvent.getPath()).isEqualTo(TEST_COMMENT_PATH);
        assertThat(testCommentProhibitedWordMatchInspectedEvent.getMatches()).isEqualTo(List.of(List.of(testProhibitedWordMatch)));
        assertThat(testCommentProhibitedWordMatchInspectedEvent.isMaskCharacterPresent()).isTrue();
    }

    @Test
    @DisplayName("빈 일치 목록으로 CommentProhibitedWordMatchInspectedEvent 반환")
    void testCreate_givenEmptyMatches_willReturnCommentProhibitedWordMatchInspectedEvent() {
        // given & when
        CommentProhibitedWordMatchInspectedEvent event =
                CommentProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH, List.of(List.of()), false);

        // then
        assertThat(event.getMatches()).isEqualTo(List.of(List.of()));
        assertThat(event.isMaskCharacterPresent()).isFalse();
    }

    @Test
    @DisplayName("postUlid가 비어 있을 때 예외 반환")
    void testCreate_givenBlankPostUlid_willThrowException() {
        // given & when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                CommentProhibitedWordMatchInspectedEvent.create("", TEST_COMMENT_PATH, List.of(List.of()), false));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_VALUE);
    }

    @Test
    @DisplayName("path가 비어 있을 때 예외 반환")
    void testCreate_givenBlankPath_willThrowException() {
        // given & when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                CommentProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, " ", List.of(List.of()), false));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_VALUE);
    }
}
