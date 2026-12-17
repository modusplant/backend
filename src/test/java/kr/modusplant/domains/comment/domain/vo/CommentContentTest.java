package kr.modusplant.domains.comment.domain.vo;

import kr.modusplant.domains.comment.common.util.domain.vo.CommentContentTestUtils;
import kr.modusplant.domains.comment.domain.exception.enums.CommentErrorCode;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class CommentContentTest implements CommentContentTestUtils {

    @Test
    @DisplayName("빈 내용으로 댓글 내용 생성 시 예외 반환")
    public void testCreate_givenBlankContent_willThrowException() {
        // given
        EmptyValueException result = assertThrows(EmptyValueException.class, () ->
                CommentContent.create(""));

        // when & then
        assertEquals(CommentErrorCode.EMPTY_COMMENT_CONTENT, result.getErrorCode());
    }

    @Test
    @DisplayName("300자의 내용으로 댓글 내용 생성")
    public void testCreate_givenContentOfMaximumLength_willReturnCommentContent() {
        // given
        String content = "a".repeat(300);

        // when & then
        assertEquals(content, CommentContent.create(content).getValue());
    }

    @Test
    @DisplayName("300자를 초과하는 내용으로 댓글 내용 생성 시 예외 반환")
    public void testCreate_givenContentOverMaximumLength_willThrowException() {
        // given
        InvalidValueException result = assertThrows(InvalidValueException.class, () ->
                CommentContent.create("a".repeat(301)));

        // when & then
        assertEquals(CommentErrorCode.INVALID_COMMENT_CONTENT, result.getErrorCode());
    }
}
