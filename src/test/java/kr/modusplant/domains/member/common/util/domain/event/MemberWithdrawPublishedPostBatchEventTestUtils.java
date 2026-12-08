package kr.modusplant.domains.member.common.util.domain.event;

import kr.modusplant.domains.member.domain.event.MemberWithdrawPublishedPostBatchEvent;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;

public interface MemberWithdrawPublishedPostBatchEventTestUtils {
    MemberWithdrawPublishedPostBatchEvent testMemberWithdrawPublishedPostBatchEvent =
            MemberWithdrawPublishedPostBatchEvent.create(TEST_POST_ULID_ARRAY);
}
