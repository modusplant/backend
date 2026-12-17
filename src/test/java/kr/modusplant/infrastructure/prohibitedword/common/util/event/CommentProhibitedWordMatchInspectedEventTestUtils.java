package kr.modusplant.infrastructure.prohibitedword.common.util.event;

import kr.modusplant.infrastructure.prohibitedword.event.CommentProhibitedWordMatchInspectedEvent;

import java.util.List;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordMatchTestUtils.testProhibitedWordMatch;

public interface CommentProhibitedWordMatchInspectedEventTestUtils {
    CommentProhibitedWordMatchInspectedEvent testCommentProhibitedWordMatchInspectedEvent =
            CommentProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH, List.of(List.of(testProhibitedWordMatch)), true);
}
