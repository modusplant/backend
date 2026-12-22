package kr.modusplant.domains.comment.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommentRegisterRollbackEventTest {

    @Test
    @DisplayName("유효한 파라미터로 CommentRegisterRollbackEvent 반환")
    void testCreate_givenValidParameters_willReturnCommentRegisterRollbackEvent() {
        CommentRegisterRollbackEvent event =
                CommentRegisterRollbackEvent.create(MEMBER_BASIC_USER_UUID, TEST_POST_ULID, TEST_COMMENT_PATH);

        assertThat(event.getAuthorId()).isEqualTo(MEMBER_BASIC_USER_UUID);
        assertThat(event.getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(event.getRequestedCommentPath()).isEqualTo(TEST_COMMENT_PATH);
    }

    @Test
    @DisplayName("authorId가 null일 때 예외 반환")
    void testCreate_givenNullAuthorId_willThrowException() {
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> CommentRegisterRollbackEvent.create(null, TEST_POST_ULID, TEST_COMMENT_PATH));

        assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
    }

    @Test
    @DisplayName("postUlid가 비어 있을 때 예외 반환")
    void testCreate_givenBlankPostUlid_willThrowException() {
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> CommentRegisterRollbackEvent.create(MEMBER_BASIC_USER_UUID, " ", TEST_COMMENT_PATH));

        assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
    }

    @Test
    @DisplayName("requestedCommentPath가 비어 있을 때 예외 반환")
    void testCreate_givenBlankRequestedCommentPath_willThrowException() {
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> CommentRegisterRollbackEvent.create(MEMBER_BASIC_USER_UUID, TEST_POST_ULID, " "));

        assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
    }
}
