package kr.modusplant.domains.account.social.adapter.controller;

import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.account.social.domain.exception.AlreadyRegisteredWithOtherProviderException;
import kr.modusplant.domains.account.social.domain.exception.SocialAccountConflictException;
import kr.modusplant.domains.account.social.domain.exception.SocialActionRequiredException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialCredentials;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClientFactory;
import kr.modusplant.domains.account.social.usecase.port.mapper.SocialIdentityMapper;
import kr.modusplant.domains.account.social.usecase.port.repository.SocialIdentityRepository;
import kr.modusplant.domains.account.social.usecase.record.SocialUserInfo;
import kr.modusplant.shared.enums.AuthProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SocialIdentityLinkController {
    private final SocialAuthClientFactory clientFactory;
    private final SocialIdentityRepository socialIdentityRepository;
    private final SocialIdentityMapper socialIdentityMapper;

    public SocialUserInfo issueSocialToken(SocialProvider provider, String code, boolean isLocal) {
        return clientFactory.getClient(provider).getTokenInfo(code, isLocal);
    }

    @Transactional
    public void linkSocialAccount(UUID currentAccountUuid, SocialProvider provider, SocialUserInfo userInfo) {
        AccountId accountId = AccountId.fromUuid(currentAccountUuid);
        SocialAccountProfile accountProfile = socialIdentityRepository.getSocialAccountProfileByAccountId(accountId);
        if (!accountProfile.getEmail().getValue().equals(userInfo.email())) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.EMAIL_MISMATCH);
        }
        if (accountProfile.getSocialCredentials().isLinked()) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.ALREADY_LINKED);
        }
        if (accountProfile.getSocialCredentials().isPureSocial()) {
            switch(accountProfile.getSocialCredentials().getProvider()) {
                case KAKAO ->  throw new AlreadyRegisteredWithOtherProviderException(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_KAKAO);
                case GOOGLE ->  throw new AlreadyRegisteredWithOtherProviderException(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_GOOGLE);
            }
        }
        AuthProvider linkedAuthProvider = socialIdentityMapper.toLinkedAuthProvider(provider);
        socialIdentityRepository.updateSocialLinkedAccount(
                accountId,
                SocialCredentials.create(linkedAuthProvider,userInfo.id())
        );
    }

    @Transactional
    public void unlinkSocialAccount(UUID currentAccountUuid, SocialProvider provider, SocialUserInfo userInfo) {
        AccountId accountId = AccountId.fromUuid(currentAccountUuid);
        SocialAccountProfile accountProfile = socialIdentityRepository.getSocialAccountProfileByAccountId(accountId);
        SocialCredentials socialCredentials = accountProfile.getSocialCredentials();
        if (socialCredentials.isPureBasic()) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.NOT_LINKED);
        } else if (socialCredentials.isPureSocial()) {
            throw new SocialActionRequiredException(SocialIdentityErrorCode.SOCIAL_WITHDRAWAL_REQUIRED);
        } else if (!accountProfile.getEmail().getValue().equals(userInfo.email())) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.EMAIL_MISMATCH);
        } else if (socialCredentials.isLinked() && matches(provider, socialCredentials)) {
            // 연동 해제
            clientFactory.getClient(provider).revokeAccess(userInfo.socialAccessToken());
            socialIdentityRepository.updateSocialUnlinkedAccount(accountId);
        } else {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.PROVIDER_MISMATCH);
        }
    }

    @Transactional
    public void deleteSocialAccount(UUID currentAccountUuid, SocialProvider provider, String socialAccessToken) {
        AccountId accountId = AccountId.fromUuid(currentAccountUuid);
        SocialAccountProfile accountProfile = socialIdentityRepository.getSocialAccountProfileByAccountId(accountId);
        SocialCredentials socialCredentials = accountProfile.getSocialCredentials();
        if (socialCredentials.isPureBasic()) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.NORMAL_USER_CANNOT_WITHDRAW);
        } else if (socialCredentials.isLinked()) {
            throw new SocialActionRequiredException(SocialIdentityErrorCode.SOCIAL_UNLINKING_REQUIRED);
        } else if (socialCredentials.isPureSocial() && matches(provider, socialCredentials)) {
            clientFactory.getClient(provider).revokeAccess(socialAccessToken);
        } else {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.PROVIDER_MISMATCH);
        }
    }

    private boolean matches(SocialProvider socialProvider, SocialCredentials socialCredentials) {
        return switch (socialProvider) {
            case KAKAO ->  socialCredentials.isKakao();
            case GOOGLE -> socialCredentials.isGoogle();
        };
    }
}
