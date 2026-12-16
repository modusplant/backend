package kr.modusplant.infrastructure.prohibitedword.common.util.event;

import kr.modusplant.infrastructure.prohibitedword.event.PostProhibitedWordMatchInspectedEvent;

import java.util.List;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordMatchTestUtils.testProhibitedWordMatch;

public interface PostProhibitedWordMatchInspectedEventTestUtils {
    PostProhibitedWordMatchInspectedEvent testPostProhibitedWordMatchInspectedEvent =
            PostProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, List.of(List.of(testProhibitedWordMatch), List.of()), true);
}
