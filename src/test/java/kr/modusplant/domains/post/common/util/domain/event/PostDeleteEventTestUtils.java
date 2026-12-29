package kr.modusplant.domains.post.common.util.domain.event;

import kr.modusplant.domains.post.domain.event.PostDeleteEvent;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;

public interface PostDeleteEventTestUtils {
    PostDeleteEvent testPostDeleteEvent = PostDeleteEvent.create(TEST_POST_ULID);
}
