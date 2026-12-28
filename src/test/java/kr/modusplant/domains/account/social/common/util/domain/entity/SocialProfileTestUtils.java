package kr.modusplant.domains.account.social.common.util.domain.entity;

import kr.modusplant.domains.account.social.common.util.domain.vo.SocialNicknameTestUtils;
import kr.modusplant.domains.account.social.domain.entity.SocialProfile;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.shared.kernel.common.util.EmailTestUtils;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_KAKAO_USER_PROVIDER_ID;

public interface SocialProfileTestUtils extends EmailTestUtils, SocialNicknameTestUtils {
    SocialProfile testKakaoSocialProfile = SocialProfile.create(SocialProvider.KAKAO, MEMBER_AUTH_KAKAO_USER_PROVIDER_ID,testKakaoUserEmail,testKakaoSocialNickname);
    SocialProfile testGoogleSocialProfile = SocialProfile.create(SocialProvider.GOOGLE, MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID, testGoogleUserEmail, testGoogleSocialNickname);
    SocialProfile testKakaoSocialProfileWithBasicEmail = SocialProfile.create(SocialProvider.KAKAO, MEMBER_AUTH_KAKAO_USER_PROVIDER_ID,testNormalUserEmail,testNormalSocialNickname);
    SocialProfile testGoogleSocialProfileWithBasicEmail = SocialProfile.create(SocialProvider.GOOGLE, MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID, testNormalUserEmail, testNormalSocialNickname);
}
