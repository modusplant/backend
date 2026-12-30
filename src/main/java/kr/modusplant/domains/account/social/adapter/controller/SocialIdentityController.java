package kr.modusplant.domains.account.social.adapter.controller;

import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.account.social.domain.entity.SocialProfile;
import kr.modusplant.domains.account.social.domain.exception.AlreadyRegisteredWithOtherProviderException;
import kr.modusplant.domains.account.social.domain.exception.SocialAccountConflictException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.domain.vo.*;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClient;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClientFactory;
import kr.modusplant.domains.account.social.usecase.port.mapper.SocialIdentityMapper;
import kr.modusplant.domains.account.social.usecase.port.repository.SocialIdentityRepository;
import kr.modusplant.domains.account.social.usecase.record.*;
import kr.modusplant.domains.account.social.usecase.request.SocialSignUpRequest;
import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.ExistsValueException;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import kr.modusplant.shared.kernel.validator.NicknameValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
public class SocialIdentityController {

    private final SocialAuthClientFactory clientFactory;
    private final SocialIdentityRepository socialIdentityRepository;
    private final SocialIdentityMapper socialIdentityMapper;
    private final ProhibitedWordHolder prohibitedWordHolder;
    private final NicknameValidator nicknameValidator;
    private final DefaultUserDetailsService defaultUserDetailsService;

    @Transactional
    public SocialLoginResult handleSocialLogin(SocialProvider provider, String code, boolean isLocal) {
        SocialAuthClient authClient = clientFactory.getClient(provider);
        SocialUserInfo socialUserInfo = authClient.getTokenInfo(code, isLocal);
        // 계정 생성 및 조회
        return classifyAccount(provider, socialIdentityMapper.toSocialProfile(provider, socialUserInfo), socialUserInfo.socialAccessToken());
    }

    private SocialLoginResult classifyAccount(SocialProvider provider, SocialProfile profile, String socialAccessToken) {
        Optional<SocialAccountProfile> existingAccountOptional =
                socialIdentityRepository.getSocialAccountProfileByEmail(Email.create(profile.getEmail().getValue()));
        // 회원가입 연결 : NEED_SIGNUP
        if (existingAccountOptional.isEmpty()) {
            return new NeedSignupResult(
                    profile.getEmail().getValue(),
                    profile.getSocialNickname().getValue(),
                    profile.getSocialCredentials().getProviderId(),
                    provider,
                    socialAccessToken);
        }
        SocialAccountProfile existingAccount = existingAccountOptional.get();
        AccountId existingAccountId = existingAccount.getAccountId();
        // 연동 연결 : NEED_LINK
        if (existingAccount.getSocialCredentials().isPureBasic()) {
            getAccountStateException(existingAccountId).ifPresent(accountStateException -> {
                clientFactory.getClient(provider).revokeAccess(socialAccessToken);
                throw accountStateException;
            });
            return new NeedLinkResult(
                    existingAccountId.getValue(),
                    existingAccount.getEmail().getValue(),
                    existingAccount.getNickname().getValue(),
                    profile.getSocialCredentials().getProviderId(),
                    provider,
                    socialAccessToken);
        }
        // 로그인
        // 다른 소셜로 가입된 계정일 경우 예외 처리
        if (!matches(provider,existingAccount.getSocialCredentials())) {
            clientFactory.getClient(provider).revokeAccess(socialAccessToken);
            switch (provider) {
                case KAKAO -> throw new AlreadyRegisteredWithOtherProviderException(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_GOOGLE);
                case GOOGLE ->  throw new AlreadyRegisteredWithOtherProviderException(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_KAKAO);
            }
        }
        // 로그인 완료 : LOGIN
        if (existingAccount.getSocialCredentials().getProviderId().equals(profile.getSocialCredentials().getProviderId())) {
            getAccountStateException(existingAccountId).ifPresent(accountStateException -> {
                throw accountStateException;
            });
            return handleExistingSocialAccount(existingAccountId);
        }
        // 같은 소셜이지만 이 이메일로 가입된 계정의 제공자 식별자가 다를 경우 예외 처리
        clientFactory.getClient(provider).revokeAccess(socialAccessToken);
        throw new SocialAccountConflictException(SocialIdentityErrorCode.PROVIDER_ID_MISMATCH);
    }

    private LoginResult handleExistingSocialAccount(AccountId accountId) {
        return socialIdentityMapper.toLoginResult(socialIdentityRepository.updateLoggedInAtAndGetProfile(accountId));
    }

    private boolean matches(SocialProvider socialProvider, SocialCredentials socialCredentials) {
        return switch (socialProvider) {
            case KAKAO ->  socialCredentials.isKakao();
            case GOOGLE -> socialCredentials.isGoogle();
        };
    }

    // 회원가입 완료
    @Transactional
    public LoginResult createNewAccount(SocialSignUpRequest signUpRequest, TempTokenInfo tempTokenInfo) {
        Optional<SocialAccountProfile> existingAccountOptional = socialIdentityRepository.getSocialAccountProfileByEmail(Email.create(tempTokenInfo.email()));
        if (existingAccountOptional.isPresent()) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.ALREADY_SIGNED_UP);
        }
        Nickname nickname = Nickname.create(signUpRequest.nickname());
        nicknameValidator.validate(nickname);
        if (socialIdentityRepository.existsByNickname(nickname)) {
            throw new ExistsValueException(KernelErrorCode.EXISTS_NICKNAME, "nickname");
        }
        NewSocialAccountProfile newAccountProfile = NewSocialAccountProfile.create(
                SocialCredentials.create(SocialProvider.toAuthProvider(tempTokenInfo.socialProvider()), tempTokenInfo.providerId()),
                Email.create(tempTokenInfo.email()),
                nickname,
                Role.USER
        );
        AgreedTerms agreedTerms = AgreedTerms.create(AgreedTermVersion.create(signUpRequest.agreedTermsOfUseVersion()),AgreedTermVersion.create(signUpRequest.agreedPrivacyPolicyVersion()),AgreedTermVersion.create(signUpRequest.agreedCommunityPolicyVersion()));
        return socialIdentityMapper.toLoginResult(socialIdentityRepository.saveSocialAccount(newAccountProfile, prohibitedWordHolder.maskProhibitedWord(signUpRequest.introduction()), agreedTerms));
    }

    // 기존 일반 계정과 연동
    @Transactional
    public LoginResult linkBasicSocialAccount(TempTokenInfo tempTokenInfo) {
        if (tempTokenInfo.accountUuid() == null) {
            throw new InvalidTokenException();
        }
        AccountId accountId = AccountId.fromUuid(tempTokenInfo.accountUuid());
        getAccountStateException(accountId).ifPresent(accountStateException -> {
            throw accountStateException;
        });
        SocialAccountProfile accountProfile = socialIdentityRepository.getSocialAccountProfileByAccountId(accountId);
        if (!accountProfile.getEmail().getValue().equals(tempTokenInfo.email())) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.EMAIL_MISMATCH);
        }

        AuthProvider linkedAuthProvider = socialIdentityMapper.toLinkedAuthProvider(tempTokenInfo.socialProvider());
        return socialIdentityMapper.toLoginResult(
                socialIdentityRepository.updateSocialLinkedAccount(accountId, SocialCredentials.create(linkedAuthProvider, tempTokenInfo.providerId()))
        );
    }

    public void unlinkSocialAccount(SocialProvider socialProvider, String socialAccessToken) {
        clientFactory.getClient(socialProvider).revokeAccess(socialAccessToken);
    }

    private Optional<BusinessAuthenticationException> getAccountStateException(AccountId accountId) {
        return defaultUserDetailsService.loadUserByUuid(accountId.getValue()).getMemberStateException();
    }
}
