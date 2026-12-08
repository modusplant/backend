package kr.modusplant.domains.member.common.util.domain.event;

import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;

import java.util.Map;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;

public interface MemberWithdrawEventTestUtils {
    Map<String, String> testChosenPostUlidCommentPathMap = Map.of(TEST_POST_ULID, TEST_COMMENT_PATH);
    MemberWithdrawEvent testMemberWithdrawEvent =
            MemberWithdrawEvent.create(MEMBER_BASIC_USER_UUID, TEST_POST_ULID_ARRAY, testChosenPostUlidCommentPathMap);
    MemberWithdrawEvent testMemberWithdrawEventWithoutPublishedPosts =
            MemberWithdrawEvent.create(MEMBER_BASIC_USER_UUID, new String[]{}, Map.of());
}
