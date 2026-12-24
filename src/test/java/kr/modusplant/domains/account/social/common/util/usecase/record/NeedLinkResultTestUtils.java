package kr.modusplant.domains.account.social.common.util.usecase.record;

import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.record.NeedLinkResult;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.*;
import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_NICKNAME;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;

public interface NeedLinkResultTestUtils {
    NeedLinkResult testNeedLinkResult =
            new NeedLinkResult(MEMBER_BASIC_USER_UUID, MEMBER_AUTH_BASIC_USER_EMAIL, MEMBER_BASIC_USER_NICKNAME,
                    MEMBER_AUTH_KAKAO_USER_PROVIDER_ID, SocialProvider.KAKAO, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
}
