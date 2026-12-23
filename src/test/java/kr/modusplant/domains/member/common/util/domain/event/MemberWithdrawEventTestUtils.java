package kr.modusplant.domains.member.common.util.domain.event;

import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;

public interface MemberWithdrawEventTestUtils {
    MemberWithdrawEvent testMemberWithdrawEvent = MemberWithdrawEvent.create(MEMBER_BASIC_USER_UUID);
}
