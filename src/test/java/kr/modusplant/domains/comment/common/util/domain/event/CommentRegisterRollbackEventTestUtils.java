package kr.modusplant.domains.comment.common.util.domain.event;

import kr.modusplant.domains.comment.domain.event.CommentRegisterRollbackEvent;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;

public interface CommentRegisterRollbackEventTestUtils {
    CommentRegisterRollbackEvent testCommentRegisterRollbackEvent =
            CommentRegisterRollbackEvent.create(MEMBER_BASIC_USER_UUID, TEST_POST_ULID, TEST_COMMENT_PATH);
}
