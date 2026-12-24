package kr.modusplant.domains.account.social.common.util.usecase.response;

import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.record.LoginResult;
import kr.modusplant.domains.account.social.usecase.record.NeedLinkResult;
import kr.modusplant.domains.account.social.usecase.record.NeedSignupResult;
import kr.modusplant.shared.enums.Role;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.*;
import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN;
import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN;
import static kr.modusplant.domains.member.common.constant.MemberConstant.*;

public interface SocialLoginResultTestUtils {
    LoginResult testKakaoLoginResult =
            new LoginResult(MEMBER_KAKAO_USER_UUID,MEMBER_AUTH_KAKAO_USER_EMAIL,MEMBER_KAKAO_USER_NICKNAME, Role.USER);

    LoginResult testGoogleLoginResult =
            new LoginResult(MEMBER_GOOGLE_USER_UUID,MEMBER_AUTH_GOOGLE_USER_EMAIL,MEMBER_GOOGLE_USER_NICKNAME, Role.USER);

    LoginResult testBasicSocialLoginResult =
            new LoginResult(MEMBER_BASIC_USER_UUID,MEMBER_AUTH_BASIC_USER_EMAIL,MEMBER_BASIC_USER_NICKNAME,Role.USER);

    NeedSignupResult testKakaoNeedSignupResult =
            new NeedSignupResult(MEMBER_AUTH_KAKAO_USER_EMAIL, MEMBER_KAKAO_USER_NICKNAME, MEMBER_AUTH_KAKAO_USER_PROVIDER_ID, SocialProvider.KAKAO, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);

    NeedSignupResult testGoogleNeedSignupResult =
            new NeedSignupResult(MEMBER_AUTH_GOOGLE_USER_EMAIL ,MEMBER_GOOGLE_USER_NICKNAME, MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID,SocialProvider.GOOGLE, TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);

    NeedLinkResult testKakaoNeedLinkResult =
            new NeedLinkResult(MEMBER_BASIC_USER_UUID,MEMBER_AUTH_BASIC_USER_EMAIL,MEMBER_BASIC_USER_NICKNAME, MEMBER_AUTH_KAKAO_USER_PROVIDER_ID,SocialProvider.KAKAO, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);

    NeedLinkResult testGoogleNeedLinkResult =
            new NeedLinkResult(MEMBER_BASIC_USER_UUID,MEMBER_AUTH_BASIC_USER_EMAIL,MEMBER_BASIC_USER_NICKNAME, MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID,SocialProvider.GOOGLE, TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);
}
