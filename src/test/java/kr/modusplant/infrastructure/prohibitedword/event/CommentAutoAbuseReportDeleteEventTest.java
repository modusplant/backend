package kr.modusplant.infrastructure.prohibitedword.event;

import kr.modusplant.shared.exception.EmptyValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.infrastructure.prohibitedword.common.util.event.CommentAutoAbuseReportDeleteEventTestUtils.testCommentAutoAbuseReportDeleteEvent;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommentAutoAbuseReportDeleteEventTest {
    @Test
    @DisplayName("유효한 파라미터로 CommentAutoAbuseReportDeleteEvent 반환")
    void testCreate_givenValidParameters_willReturnCommentAutoAbuseReportDeleteEvent() {
        assertThat(testCommentAutoAbuseReportDeleteEvent.getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(testCommentAutoAbuseReportDeleteEvent.getPath()).isEqualTo(TEST_COMMENT_PATH);
    }

    @Test
    @DisplayName("postUlid가 비어 있을 때 예외 반환")
    void testCreate_givenBlankPostUlid_willThrowException() {
        // given & when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                CommentAutoAbuseReportDeleteEvent.create("", TEST_COMMENT_PATH));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_VALUE);
    }

    @Test
    @DisplayName("path가 비어 있을 때 예외 반환")
    void testCreate_givenBlankPath_willThrowException() {
        // given & when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                CommentAutoAbuseReportDeleteEvent.create(TEST_POST_ULID, " "));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_VALUE);
    }
}
