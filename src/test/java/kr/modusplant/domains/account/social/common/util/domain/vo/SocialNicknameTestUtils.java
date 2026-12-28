package kr.modusplant.domains.account.social.common.util.domain.vo;

import kr.modusplant.domains.account.social.domain.vo.SocialNickname;

import static kr.modusplant.domains.member.common.constant.MemberConstant.*;

public interface SocialNicknameTestUtils {
    SocialNickname testNormalSocialNickname = SocialNickname.create(MEMBER_BASIC_USER_NICKNAME);
    SocialNickname testKakaoSocialNickname = SocialNickname.create(MEMBER_KAKAO_USER_NICKNAME);
    SocialNickname testGoogleSocialNickname = SocialNickname.create(MEMBER_GOOGLE_USER_NICKNAME);
}
