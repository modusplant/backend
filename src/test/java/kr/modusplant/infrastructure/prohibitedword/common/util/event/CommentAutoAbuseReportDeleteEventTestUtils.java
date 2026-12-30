package kr.modusplant.infrastructure.prohibitedword.common.util.event;

import kr.modusplant.infrastructure.prohibitedword.event.CommentAutoAbuseReportDeleteEvent;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;

public interface CommentAutoAbuseReportDeleteEventTestUtils {
    CommentAutoAbuseReportDeleteEvent testCommentAutoAbuseReportDeleteEvent = CommentAutoAbuseReportDeleteEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH);
}
