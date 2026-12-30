package kr.modusplant.infrastructure.prohibitedword.common.util.event;

import kr.modusplant.infrastructure.prohibitedword.event.PostAutoAbuseReportEvent;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;

public interface PostAutoAbuseReportEventTestUtils {
    PostAutoAbuseReportEvent testPostAutoAbuseReportEvent = PostAutoAbuseReportEvent.create(TEST_POST_ULID);
}
