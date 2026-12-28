package kr.modusplant.domains.account.social.common.util.domain.vo;

import kr.modusplant.domains.account.social.domain.vo.SocialAccountId;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;

public interface SocialAccountIdTestUtils {
    SocialAccountId testSocialAccountId = SocialAccountId.create(MEMBER_BASIC_USER_UUID);
}
