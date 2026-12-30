package kr.modusplant.infrastructure.prohibitedword.event;

import kr.modusplant.shared.exception.EmptyValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.infrastructure.prohibitedword.common.util.event.PostAutoAbuseReportDeleteEventTestUtils.testPostAutoAbuseReportDeleteEvent;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostAutoAbuseReportDeleteEventTest {
    @Test
    @DisplayName("유효한 파라미터로 PostAutoAbuseReportDeleteEvent 반환")
    void testCreate_givenValidParameters_willReturnPostAutoAbuseReportDeleteEvent() {
        assertThat(testPostAutoAbuseReportDeleteEvent.getPostUlid()).isEqualTo(TEST_POST_ULID);
    }

    @Test
    @DisplayName("postUlid가 비어 있을 때 예외 반환")
    void testCreate_givenBlankPostUlid_willThrowException() {
        // given & when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                PostAutoAbuseReportDeleteEvent.create(""));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_VALUE);
    }
}
