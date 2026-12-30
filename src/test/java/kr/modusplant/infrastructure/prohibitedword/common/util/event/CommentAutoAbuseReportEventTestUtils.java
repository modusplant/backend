package kr.modusplant.infrastructure.prohibitedword.common.util.event;

import kr.modusplant.infrastructure.prohibitedword.event.CommentAutoAbuseReportEvent;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;

public interface CommentAutoAbuseReportEventTestUtils {
    CommentAutoAbuseReportEvent testCommentAutoAbuseReportEvent = CommentAutoAbuseReportEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH);
}
