package kr.modusplant.domains.account.social.common.util.domain.vo;

import kr.modusplant.domains.account.shared.kernel.common.util.AccountIdTestUtils;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.kernel.common.util.EmailTestUtils;
import kr.modusplant.shared.kernel.common.util.NicknameTestUtils;

public interface SocialAccountProfileTestUtils extends AccountIdTestUtils, SocialCredentialsTestUtils, EmailTestUtils, NicknameTestUtils {
    SocialAccountProfile testBasicSocialAccountProfile = SocialAccountProfile.create(testNormalMemberId,testBasicSocialCredentials,testNormalUserEmail,testNormalUserNickname, Role.USER);
    SocialAccountProfile testKakaoSocialAccountProfile = SocialAccountProfile.create(testKakaoAccountId,testKakaoSocialCredentials,testKakaoUserEmail,testKakaoUserNickname, Role.USER);
    SocialAccountProfile testGoogleSocialAccountProfile = SocialAccountProfile.create(testGoogleAccountId,testGoogleSocialCredentials,testGoogleUserEmail,testGoogleUserNickname, Role.USER);
    SocialAccountProfile testKakaoSocialAccountProfileWithBasicEmail = SocialAccountProfile.create(testKakaoAccountId,testKakaoSocialCredentials,testNormalUserEmail,testNormalUserNickname, Role.USER);
    SocialAccountProfile testGoogleSocialAccountProfileWithBasicEmail = SocialAccountProfile.create(testGoogleAccountId,testGoogleSocialCredentials,testNormalUserEmail,testNormalUserNickname, Role.USER);
    SocialAccountProfile testBasicKakaoSocialAccountProfile = SocialAccountProfile.create(testNormalMemberId,testBasicKakaoSocialCredentials,testNormalUserEmail,testNormalUserNickname, Role.USER);
    SocialAccountProfile testBasicGoogleSocialAccountProfile = SocialAccountProfile.create(testNormalMemberId,testBasicGoogleSocialCredentials,testNormalUserEmail,testNormalUserNickname, Role.USER);
}
