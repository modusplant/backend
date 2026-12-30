package kr.modusplant.infrastructure.prohibitedword.common.util.event;

import kr.modusplant.infrastructure.prohibitedword.event.PostAutoAbuseReportDeleteEvent;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;

public interface PostAutoAbuseReportDeleteEventTestUtils {
    PostAutoAbuseReportDeleteEvent testPostAutoAbuseReportDeleteEvent = PostAutoAbuseReportDeleteEvent.create(TEST_POST_ULID);
}
