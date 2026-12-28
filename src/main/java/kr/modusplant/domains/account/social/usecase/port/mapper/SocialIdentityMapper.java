package kr.modusplant.domains.account.social.usecase.port.mapper;

import kr.modusplant.domains.account.social.domain.entity.SocialProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.record.LoginResult;
import kr.modusplant.domains.account.social.usecase.record.SocialUserInfo;
import kr.modusplant.shared.enums.AuthProvider;

public interface SocialIdentityMapper {
    SocialProfile toSocialProfile(SocialProvider provider, SocialUserInfo userInfo);

    AuthProvider toLinkedAuthProvider(SocialProvider socialProvider);

    LoginResult toLoginResult(SocialAccountProfile socialAccountProfile);
}
