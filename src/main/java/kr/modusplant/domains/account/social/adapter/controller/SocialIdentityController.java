package kr.modusplant.domains.account.social.adapter.controller;

import kr.modusplant.domains.account.shared.kernel.AccountId;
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
import kr.modusplant.shared.exception.InvalidValueException;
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
        // 회원 생성 및 조회
        return classifyMember(socialIdentityMapper.toSocialProfile(provider,socialUserInfo), socialUserInfo.socialAccessToken());
    }

    private SocialLoginResult classifyMember(SocialProfile profile, String socialAccessToken) {
        Optional<SocialMemberProfile> existingMemberOptional =
                socialIdentityRepository.getSocialMemberProfileByEmail(Email.create(profile.getEmail().getValue()));
        // 회원가입 연결 : NEED_SIGNUP
        if (existingMemberOptional.isEmpty()) {
            return new NeedSignupResult(
                    profile.getEmail().getValue(),
                    profile.getSocialNickname(),
                    profile.getProviderId(),
                    profile.getSocialProvider(),
                    socialAccessToken);
        }
        SocialMemberProfile existingMember = existingMemberOptional.get();
        // 연동 연결 : NEED_LINK
        if (existingMember.getSocialCredentials().isPureBasic()) {
            getMemberStateException(existingMember.getAccountId()).ifPresent(memberStateException -> {
                clientFactory.getClient(profile.getSocialProvider()).revokeAccess(socialAccessToken);
                throw memberStateException;
            });
            return new NeedLinkResult(
                    existingMember.getAccountId().getValue(),
                    existingMember.getEmail().getValue(),
                    existingMember.getNickname().getValue(),
                    profile.getProviderId(),
                    profile.getSocialProvider(),
                    socialAccessToken);
        }
        // 로그인
        // 다른 소셜로 가입된 계정일 경우 예외 처리
        if (!matches(profile.getSocialProvider(),existingMember.getSocialCredentials())) {
            clientFactory.getClient(profile.getSocialProvider()).revokeAccess(socialAccessToken);
            switch (profile.getSocialProvider()) {
                case KAKAO -> throw new AlreadyRegisteredWithOtherProviderException(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_GOOGLE);
                case GOOGLE ->  throw new AlreadyRegisteredWithOtherProviderException(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_KAKAO);
            }
        }
        // 로그인 완료 : LOGIN
        if (existingMember.getSocialCredentials().getProviderId().equals(profile.getProviderId())) {
            getMemberStateException(existingMember.getAccountId()).ifPresent(memberStateException -> {
                throw memberStateException;
            });
            return handleExistingSocialMember(existingMember.getAccountId());
        }
        throw new InvalidValueException(SocialIdentityErrorCode.INVALID_PROVIDER_ID, "providerId");
    }

    private LoginResult handleExistingSocialMember(AccountId accountId) {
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
    public LoginResult createNewMember(SocialSignUpRequest signUpRequest, TempTokenInfo tempTokenInfo) {
        Optional<SocialMemberProfile> member = socialIdentityRepository.getSocialMemberProfileByEmail(Email.create(tempTokenInfo.email()));
        if (member.isPresent()) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.ALREADY_SIGNED_UP);
        }
        Nickname nickname = Nickname.create(signUpRequest.nickname());
        nicknameValidator.validate(nickname);
        if (socialIdentityRepository.existsByNickname(nickname)) {
            throw new ExistsValueException(KernelErrorCode.EXISTS_NICKNAME, "nickname");
        }
        SocialMemberProfile memberProfile = SocialMemberProfile.createNewMember(
                SocialCredentials.create(socialIdentityMapper.toSocialAuthProvider(tempTokenInfo.socialProvider()), tempTokenInfo.providerId()),
                Email.create(tempTokenInfo.email()),
                nickname,
                Role.USER
        );
        AgreedTerms agreedTerms = AgreedTerms.create(AgreedTermVersion.create(signUpRequest.agreedTermsOfUseVersion()),AgreedTermVersion.create(signUpRequest.agreedPrivacyPolicyVersion()),AgreedTermVersion.create(signUpRequest.agreedCommunityPolicyVersion()));
        return socialIdentityMapper.toLoginResult(socialIdentityRepository.saveSocialMember(memberProfile, prohibitedWordHolder.maskProhibitedWord(signUpRequest.introduction()), agreedTerms));
    }

    // 기존 일반 계정과 연동
    @Transactional
    public LoginResult linkBasicSocialMember(TempTokenInfo tempTokenInfo) {
        if (tempTokenInfo.memberUuid() == null) {
            throw new InvalidTokenException();
        }
        AccountId accountId = AccountId.fromUuid(tempTokenInfo.memberUuid());
        getMemberStateException(accountId).ifPresent(memberStateException -> {
            throw memberStateException;
        });
        // 연동 대기 중에 회원의 이메일이 바뀌면 소셜 계정의 이메일과 달라짐
        SocialMemberProfile memberProfile = socialIdentityRepository.getSocialMemberProfileByAccountId(accountId);
        if (!memberProfile.getEmail().getValue().equals(tempTokenInfo.email())) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.EMAIL_MISMATCH);
        }

        AuthProvider linkedAuthProvider = socialIdentityMapper.toLinkedAuthProvider(tempTokenInfo.socialProvider());
        return socialIdentityMapper.toLoginResult(
                socialIdentityRepository.updateSocialLinkedMember(accountId, SocialCredentials.create(linkedAuthProvider, tempTokenInfo.providerId()))
        );
    }

    public void unlinkSocialAccount(SocialProvider socialProvider, String socialAccessToken) {
        clientFactory.getClient(socialProvider).revokeAccess(socialAccessToken);
    }

    private Optional<BusinessAuthenticationException> getMemberStateException(AccountId accountId) {
        return defaultUserDetailsService.loadUserByUuid(accountId.getValue()).getMemberStateException();
    }
}
