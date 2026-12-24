package kr.modusplant.domains.notification.domain.vo;

import kr.modusplant.domains.notification.domain.exception.enums.NotificationErrorCode;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class CommentPathTest {

    @Test
    @DisplayName("유효한 경로로 CommentPath 반환")
    void testCreate_givenValidPath_willReturnCommentPath() {
        assertEquals("1.2.3", CommentPath.create("1.2.3").getPath());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("비어 있는 경로에 대한 예외 반환")
    void testCreate_givenBlankPath_willThrowException(String path) {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () -> CommentPath.create(path));

        // then
        assertEquals(NotificationErrorCode.EMPTY_COMMENT_PATH, exception.getErrorCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "0", "1..2", "1.0"})
    @DisplayName("형식에 맞지 않는 경로에 대한 예외 반환")
    void testCreate_givenInvalidPath_willThrowException(String path) {
        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class, () -> CommentPath.create(path));

        // then
        assertEquals(NotificationErrorCode.INVALID_COMMENT_PATH, exception.getErrorCode());
    }

    @Test
    @DisplayName("대댓글 경로에서 상위 CommentPath 반환")
    void testExtractParentPath_givenReplyPath_willReturnCommentPath() {
        assertEquals(CommentPath.create("1.2"), CommentPath.create("1.2.3").extractParentPath());
    }

    @Test
    @DisplayName("상위 댓글이 없는 경로에 대한 예외 반환")
    void testExtractParentPath_givenRootPath_willThrowException() {
        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class, () -> CommentPath.create("1").extractParentPath());

        // then
        assertEquals(NotificationErrorCode.NOT_EXIST_PARENT_COMMENT, exception.getErrorCode());
    }
}
