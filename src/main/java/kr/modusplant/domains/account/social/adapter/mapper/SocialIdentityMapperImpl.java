package kr.modusplant.domains.account.social.adapter.mapper;

import kr.modusplant.domains.account.social.domain.entity.SocialProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialNickname;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.port.mapper.SocialIdentityMapper;
import kr.modusplant.domains.account.social.usecase.record.LoginResult;
import kr.modusplant.domains.account.social.usecase.record.SocialUserInfo;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.kernel.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SocialIdentityMapperImpl implements SocialIdentityMapper {

    @Override
    public SocialProfile toSocialProfile(SocialProvider provider, SocialUserInfo userInfo) {
        return SocialProfile.create(
                provider,
                userInfo.id(),
                Email.create(userInfo.email()),
                SocialNickname.create(userInfo.nickname())
        );
    }

    @Override
    public AuthProvider toLinkedAuthProvider(SocialProvider socialProvider) {
        return switch (socialProvider) {
            case KAKAO -> AuthProvider.BASIC_KAKAO;
            case GOOGLE ->  AuthProvider.BASIC_GOOGLE;
        };
    }

    @Override
    public LoginResult toLoginResult(SocialAccountProfile socialAccountProfile) {
        return new LoginResult(
                socialAccountProfile.getAccountId().getValue(),
                socialAccountProfile.getEmail().getValue(),
                socialAccountProfile.getNickname().getValue(),
                socialAccountProfile.getRole()
        );
    }
}
