package kr.modusplant.domains.member.common.util.domain.aggregate;

import kr.modusplant.domains.member.domain.aggregate.Member;

import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberStatusTestUtils.testMemberActiveStatus;
import static kr.modusplant.shared.kernel.common.util.NicknameTestUtils.testNormalUserNickname;

public interface MemberTestUtils {
    Member testMember =
            Member.create(testMemberId, testMemberActiveStatus, testNormalUserNickname);
}
