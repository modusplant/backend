package kr.modusplant.domains.account.social.adapter.controller;

import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.account.social.common.util.domain.entity.SocialProfileTestUtils;
import kr.modusplant.domains.account.social.common.util.domain.vo.AgreedTermsTestUtils;
import kr.modusplant.domains.account.social.common.util.domain.vo.SocialAccountProfileTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.record.TempTokenInfoTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.request.SocialAuthRequestTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.request.SocialSignUpRequestTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.response.SocialLoginResultTestUtils;
import kr.modusplant.domains.account.social.domain.entity.SocialProfile;
import kr.modusplant.domains.account.social.domain.exception.AlreadyRegisteredWithOtherProviderException;
import kr.modusplant.domains.account.social.domain.exception.SocialAccountConflictException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.domain.vo.NewSocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialCredentials;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.domain.vo.nullobject.EmptySocialNickname;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClient;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClientFactory;
import kr.modusplant.domains.account.social.usecase.port.mapper.SocialIdentityMapper;
import kr.modusplant.domains.account.social.usecase.port.repository.SocialIdentityRepository;
import kr.modusplant.domains.account.social.usecase.record.*;
import kr.modusplant.domains.account.social.usecase.request.SocialSignUpRequest;
import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordHolderTestUtils;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.ExistsValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import kr.modusplant.shared.kernel.validator.NicknameValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN;
import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class SocialIdentityControllerTest implements SocialAuthRequestTestUtils, SocialSignUpRequestTestUtils, SocialAccountProfileTestUtils, SocialProfileTestUtils,
        AgreedTermsTestUtils, SocialLoginResultTestUtils, TempTokenInfoTestUtils {
    private final ProhibitedWordHolder prohibitedWordHolder = ProhibitedWordHolderTestUtils.createProhibitedWordHolder();

    private final SocialAuthClientFactory clientFactory = mock(SocialAuthClientFactory.class);
    private final SocialIdentityRepository socialIdentityRepository = mock(SocialIdentityRepository.class);
    private final SocialIdentityMapper socialIdentityMapper = mock(SocialIdentityMapper.class);
    private final NicknameValidator nicknameValidator = mock(NicknameValidator.class);
    private final DefaultUserDetailsService defaultUserDetailsService = mock(DefaultUserDetailsService.class);
    private final SocialIdentityController socialIdentityController = new SocialIdentityController(clientFactory,socialIdentityRepository,socialIdentityMapper,prohibitedWordHolder,nicknameValidator,defaultUserDetailsService);

    private static Stream<Arguments> provideBannedAndInactiveUserDetails() {
        return Stream.of(
                Arguments.of(DefaultUserDetails.builder().isActive(true).isBanned(true).build(), SecurityErrorCode.BANNED),
                Arguments.of(DefaultUserDetails.builder().isActive(false).build(), SecurityErrorCode.INACTIVE));
    }

    @Test
    @DisplayName("최초 계정 로그인시 NeedSignupResult 반환하기")
    void testHandleSocialLogin_givenSocialProviderAndSocialAccessToken_willReturnSocialLoginResult() {
        // given
        String code = testKakaoLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code,false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO,userInfo)).willReturn(testKakaoSocialProfile);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testKakaoSocialProfile.getEmail())).willReturn(Optional.empty());

        // when
        SocialLoginResult result = socialIdentityController.handleSocialLogin(SocialProvider.KAKAO,code, false);

        // then
        assertEquals(testKakaoNeedSignupResult, result);
        assertThat(result).isInstanceOf(NeedSignupResult.class);
        verify(clientFactory).getClient(SocialProvider.KAKAO);
        verify(authClient).getTokenInfo(code, false);
        verify(userInfo).socialAccessToken();
        verify(socialIdentityMapper).toSocialProfile(SocialProvider.KAKAO,userInfo);
        verify(socialIdentityRepository).getSocialAccountProfileByEmail(testKakaoSocialProfile.getEmail());
    }

    @Test
    @DisplayName("소셜 닉네임이 없는 최초 계정 로그인 시 NeedSignupResult 반환")
    void testHandleSocialLogin_givenEmptySocialNickname_willReturnNeedSignupResult() {
        // given
        String code = testKakaoLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        SocialProfile profileWithoutNickname = SocialProfile.create(SocialProvider.KAKAO,
                testKakaoSocialProfile.getSocialCredentials().getProviderId(), testKakaoSocialProfile.getEmail(), EmptySocialNickname.create());
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO, userInfo)).willReturn(profileWithoutNickname);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(profileWithoutNickname.getEmail())).willReturn(Optional.empty());

        // when
        SocialLoginResult result = socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code, false);

        // then
        assertEquals(new NeedSignupResult(profileWithoutNickname.getEmail().getValue(), null,
                profileWithoutNickname.getSocialCredentials().getProviderId(), SocialProvider.KAKAO, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN), result);
        verify(socialIdentityRepository).getSocialAccountProfileByEmail(profileWithoutNickname.getEmail());
    }

    @Test
    @DisplayName("기존 계정이고 최초 소셜 로그인 시 NeedLinkResult 반환하기")
    void testHandleSocialLogin_givenNewSocialAccountSocialProfile_willReturnNeedLinkResult() {
        // given
        String code = testKakaoLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO,userInfo)).willReturn(testKakaoSocialProfileWithBasicEmail);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail()))
                .willReturn(Optional.of(testBasicSocialAccountProfile));
        given(defaultUserDetailsService.loadUserByUuid(testBasicSocialAccountProfile.getAccountId().getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());

        // when
        SocialLoginResult result = socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code, false);

        // then
        assertEquals(testKakaoNeedLinkResult, result);
        assertThat(result).isInstanceOf(NeedLinkResult.class);
        verify(clientFactory).getClient(SocialProvider.KAKAO);
        verify(authClient).getTokenInfo(code, false);
        verify(userInfo).socialAccessToken();
        verify(socialIdentityMapper).toSocialProfile(SocialProvider.KAKAO,userInfo);
        verify(socialIdentityRepository).getSocialAccountProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail());
    }

    @Test
    @DisplayName("기존 다른 소셜 계정일 경우 예외 처리하기")
    void testHandleSocialLogin_givenSocialProfileWithOtherProvider_willThrowException() {
        // given
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        String code = testKakaoLoginRequest.code();
        SocialUserInfo userInfo = mock(SocialUserInfo.class);

        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO,userInfo)).willReturn(testKakaoSocialProfileWithBasicEmail);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail())).willReturn(Optional.of(testGoogleSocialAccountProfileWithBasicEmail));
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);

        // when & then
        assertThatThrownBy(() -> socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code,false))
                .isInstanceOf(AlreadyRegisteredWithOtherProviderException.class);
        verify(socialIdentityRepository).getSocialAccountProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail());
        verify(authClient).revokeAccess(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
    }

    @Test
    @DisplayName("구글 로그인 시 카카오로 가입된 계정이면 예외 반환")
    void testHandleSocialLogin_givenKakaoAccountOnGoogleLogin_willThrowException() {
        // given
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        String code = testGoogleLoginRequest.code();
        SocialUserInfo userInfo = mock(SocialUserInfo.class);

        given(clientFactory.getClient(SocialProvider.GOOGLE)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.GOOGLE, userInfo)).willReturn(testGoogleSocialProfile);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testGoogleSocialProfile.getEmail()))
                .willReturn(Optional.of(testKakaoSocialAccountProfile));

        // when & then
        assertThatThrownBy(() -> socialIdentityController.handleSocialLogin(SocialProvider.GOOGLE, code, false))
                .isInstanceOf(AlreadyRegisteredWithOtherProviderException.class)
                .extracting("errorCode").isEqualTo(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_KAKAO);
        verify(authClient).revokeAccess(TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);
    }

    @Test
    @DisplayName("기존 소셜 계정일 경우 로그인 완료하기")
    void testHandleSocialLogin_givenExistingSocialAccountSocialAccountProfile_willReturnLoginResult() {
        // given
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        String code = testGoogleLoginRequest.code();
        SocialUserInfo userInfo = mock(SocialUserInfo.class);

        given(clientFactory.getClient(SocialProvider.GOOGLE)).willReturn(authClient);
        given(authClient.getTokenInfo(code,false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.GOOGLE, userInfo)).willReturn(testGoogleSocialProfile);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testGoogleSocialProfile.getEmail())).willReturn(Optional.of(testGoogleSocialAccountProfile));
        given(defaultUserDetailsService.loadUserByUuid(testGoogleSocialAccountProfile.getAccountId().getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());
        given(socialIdentityRepository.updateLoggedInAtAndGetProfile(testGoogleAccountId)).willReturn(testGoogleSocialAccountProfile);
        given(socialIdentityMapper.toLoginResult(testGoogleSocialAccountProfile)).willReturn(testGoogleLoginResult);

        // when
        SocialLoginResult result = socialIdentityController.handleSocialLogin(SocialProvider.GOOGLE, code,false);

        // then
        assertEquals(testGoogleLoginResult, result);
        assertThat(result).isInstanceOf(LoginResult.class);
        verify(socialIdentityRepository).getSocialAccountProfileByEmail(testGoogleSocialProfile.getEmail());
        verify(socialIdentityRepository).updateLoggedInAtAndGetProfile(testGoogleAccountId);
        verify(socialIdentityMapper).toLoginResult(testGoogleSocialAccountProfile);
    }

    @ParameterizedTest
    @MethodSource("provideBannedAndInactiveUserDetails")
    @DisplayName("연동 대기 대상인 정지되거나 비활성인 계정의 소셜 로그인 시 예외 반환")
    void testHandleSocialLogin_givenBannedOrInactiveAccountToLink_willThrowException(DefaultUserDetails userDetails, SecurityErrorCode errorCode) {
        // given
        String code = testKakaoLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO, userInfo)).willReturn(testKakaoSocialProfileWithBasicEmail);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail())).willReturn(Optional.of(testBasicSocialAccountProfile));
        given(defaultUserDetailsService.loadUserByUuid(testBasicSocialAccountProfile.getAccountId().getValue())).willReturn(userDetails);

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code, false));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(errorCode);
        verify(authClient).revokeAccess(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
    }

    @ParameterizedTest
    @MethodSource("provideBannedAndInactiveUserDetails")
    @DisplayName("정지되거나 비활성인 소셜 계정의 소셜 로그인 시 예외 반환")
    void testHandleSocialLogin_givenBannedOrInactiveSocialAccount_willThrowException(DefaultUserDetails userDetails, SecurityErrorCode errorCode) {
        // given
        String code = testGoogleLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.GOOGLE)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.GOOGLE, userInfo)).willReturn(testGoogleSocialProfile);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testGoogleSocialProfile.getEmail())).willReturn(Optional.of(testGoogleSocialAccountProfile));
        given(defaultUserDetailsService.loadUserByUuid(testGoogleSocialAccountProfile.getAccountId().getValue())).willReturn(userDetails);

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.handleSocialLogin(SocialProvider.GOOGLE, code, false));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(errorCode);
        verify(authClient, never()).revokeAccess(any());
        verify(socialIdentityRepository, never()).updateLoggedInAtAndGetProfile(any());
    }

    @Test
    @DisplayName("저장된 제공자 id와 다른 제공자 id로 소셜 로그인 시 예외 반환")
    void testHandleSocialLogin_givenMismatchedProviderId_willThrowException() {
        // given
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        String code = testKakaoLoginRequest.code();
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        SocialAccountProfile differentProviderIdProfile = SocialAccountProfile.create(
                AccountId.fromUuid(UUID.randomUUID()),
                SocialCredentials.createKakao("9999999999"),  // 다른 providerId
                Email.create("test@kakao.com"),
                Nickname.create("테스트"),
                Role.USER
        );
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code,false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO, userInfo)).willReturn(testKakaoSocialProfile);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(any())).willReturn(Optional.of(differentProviderIdProfile));

        // when
        SocialAccountConflictException exception = assertThrows(SocialAccountConflictException.class,
                () -> socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code, false));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SocialIdentityErrorCode.PROVIDER_ID_MISMATCH);
        verify(authClient).revokeAccess(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        verify(socialIdentityRepository, never()).updateLoggedInAtAndGetProfile(any());
    }

    @Test
    @DisplayName("SocialSignupRequest와 TempToken이 주어졌을 때 회원가입 진행")
    void testCreateNewAccount_givenSocialSignupRequestAndTempTokenInfo_willReturnLoginResult() {
        // given
        SocialSignUpRequest signUpRequest = testSocialSignUpRequest;
        TempTokenInfo tempTokenInfo = testGoogleTempTokenInfoWithBasicEmail;
        NewSocialAccountProfile newSocialAccountProfile = NewSocialAccountProfile.create(
                SocialCredentials.createGoogle(tempTokenInfo.providerId()),
                Email.create(tempTokenInfo.email()),Nickname.create(signUpRequest.nickname()),Role.USER);
        SocialAccountProfile savedSocialAccountProfile = testGoogleSocialAccountProfileWithBasicEmail;
        given(socialIdentityRepository.getSocialAccountProfileByEmail(Email.create(tempTokenInfo.email()))).willReturn(Optional.empty());
        given(socialIdentityRepository.saveSocialAccount(newSocialAccountProfile,signUpRequest.introduction(),testAgreedTerms)).willReturn(savedSocialAccountProfile);
        given(socialIdentityMapper.toLoginResult(savedSocialAccountProfile)).willReturn(testBasicSocialLoginResult);

        // when
        LoginResult result = socialIdentityController.createNewAccount(signUpRequest,tempTokenInfo);

        // then
        assertThat(result).isNotNull();
        assertEquals(tempTokenInfo.email(),result.email());
        assertEquals(signUpRequest.nickname(),result.nickname());
    }

    @Test
    @DisplayName("이미 존재하는 계정이라면 예외 발생")
    void testCreateNewAccount_givenExistingAccount_willThrowException() {
        // given
        given(socialIdentityRepository.getSocialAccountProfileByEmail(any())).willReturn(Optional.of(testGoogleSocialAccountProfile));

        // when & then
        assertThatThrownBy(() -> socialIdentityController.createNewAccount(testSocialSignUpRequest, testGoogleTempTokenInfo))
                .isInstanceOf(SocialAccountConflictException.class);
    }

    @Test
    @DisplayName("금지된 말을 포함한 닉네임으로 예외 반환")
    void testCreateNewAccount_givenNicknameWithProhibitedWord_willThrowException() {
        // given
        given(socialIdentityRepository.getSocialAccountProfileByEmail(any())).willReturn(Optional.empty());
        doThrow(new kr.modusplant.shared.exception.InvalidValueException(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME, "nickname"))
                .when(nicknameValidator).validate(any());

        // when
        kr.modusplant.shared.exception.InvalidValueException exception = org.junit.jupiter.api.Assertions.assertThrows(
                kr.modusplant.shared.exception.InvalidValueException.class,
                () -> socialIdentityController.createNewAccount(testSocialSignUpRequest, testGoogleTempTokenInfo));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME);
        verify(socialIdentityRepository, never()).saveSocialAccount(any(), any(), any());
    }

    @Test
    @DisplayName("이미 존재하는 닉네임으로 예외 반환")
    void testCreateNewAccount_givenExistingNickname_willThrowException() {
        // given
        given(socialIdentityRepository.getSocialAccountProfileByEmail(any())).willReturn(Optional.empty());
        given(socialIdentityRepository.existsByNickname(Nickname.create(testSocialSignUpRequest.nickname()))).willReturn(true);

        // when
        ExistsValueException exception = org.junit.jupiter.api.Assertions.assertThrows(ExistsValueException.class,
                () -> socialIdentityController.createNewAccount(testSocialSignUpRequest, testGoogleTempTokenInfo));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(KernelErrorCode.EXISTS_NICKNAME);
        verify(socialIdentityRepository, never()).saveSocialAccount(any(), any(), any());
    }

    @Test
    @DisplayName("TempToken 정보가 주어졌을 때 연동 진행")
    void testLinkBasicSocialAccount_givenTempTokenInfo_willReturnLoginResult() {
        AuthProvider linkedAuthProvider = AuthProvider.BASIC_KAKAO;
        TempTokenInfo tokenInfo = testKakaoTempTokenInfoWithBasicEmail;
        SocialAccountProfile accountProfile = testBasicKakaoSocialAccountProfile;
        given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicSocialAccountProfile);
        given(defaultUserDetailsService.loadUserByUuid(testBasicSocialAccountProfile.getAccountId().getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());
        given(socialIdentityMapper.toLinkedAuthProvider(tokenInfo.socialProvider())).willReturn(linkedAuthProvider);
        given(socialIdentityRepository.updateSocialLinkedAccount(testNormalMemberId,accountProfile.getSocialCredentials())).willReturn(accountProfile);
        given(socialIdentityMapper.toLoginResult(accountProfile)).willReturn(testBasicSocialLoginResult);

        // when
        LoginResult result = socialIdentityController.linkBasicSocialAccount(tokenInfo);

        // then
        assertThat(result).isNotNull();
        assertEquals(result.email(),tokenInfo.email());
        assertEquals(result.nickname(),accountProfile.getNickname().getValue());
    }

    @Test
    @DisplayName("계정 식별자가 없는 TempToken 정보로 연동 시 예외 반환")
    void testLinkBasicSocialAccount_givenTempTokenInfoWithoutAccountUuid_willThrowException() {
        // when & then
        assertThrows(InvalidTokenException.class,
                () -> socialIdentityController.linkBasicSocialAccount(testKakaoTempTokenInfo));
        verifyNoInteractions(socialIdentityRepository);
    }

    @Test
    @DisplayName("연동 대기 중에 이메일이 바뀐 계정의 TempToken 정보로 연동 시 예외 반환")
    void testLinkBasicSocialAccount_givenAccountWithChangedEmail_willThrowException() {
        // given
        SocialAccountProfile accountProfile = SocialAccountProfile.create(
                testNormalMemberId, testBasicSocialCredentials, testKakaoUserEmail, testNormalUserNickname, Role.USER);
        given(defaultUserDetailsService.loadUserByUuid(testNormalMemberId.getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());
        given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(accountProfile);

        // when
        SocialAccountConflictException exception = assertThrows(SocialAccountConflictException.class,
                () -> socialIdentityController.linkBasicSocialAccount(testKakaoTempTokenInfoWithBasicEmail));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SocialIdentityErrorCode.EMAIL_MISMATCH);
        verify(socialIdentityRepository, never()).updateSocialLinkedAccount(any(), any());
    }

    @Test
    @DisplayName("탈퇴한 계정의 TempToken 정보로 연동 시 같은 이메일로 재가입한 계정이 있어도 예외 반환")
    void testLinkBasicSocialAccount_givenWithdrawnAccount_willThrowException() {
        // given
        SocialAccountProfile rejoinedAccountProfile = SocialAccountProfile.create(
                AccountId.fromUuid(UUID.randomUUID()), testBasicSocialCredentials, testNormalUserEmail, testNormalUserNickname, Role.USER);
        given(socialIdentityRepository.getSocialAccountProfileByEmail(testNormalUserEmail)).willReturn(Optional.of(rejoinedAccountProfile));
        given(defaultUserDetailsService.loadUserByUuid(testNormalMemberId.getValue()))
                .willReturn(DefaultUserDetails.builder().isActive(true).isWithdrawn(true).build());

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.linkBasicSocialAccount(testKakaoTempTokenInfoWithBasicEmail));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SecurityErrorCode.WITHDRAWN);
        verify(socialIdentityRepository, never()).updateSocialLinkedAccount(any(), any());
    }

    @ParameterizedTest
    @MethodSource("provideBannedAndInactiveUserDetails")
    @DisplayName("정지되거나 비활성인 계정의 TempToken 정보로 연동 시 예외 반환")
    void testLinkBasicSocialAccount_givenBannedOrInactiveAccount_willThrowException(DefaultUserDetails userDetails, SecurityErrorCode errorCode) {
        // given
        given(defaultUserDetailsService.loadUserByUuid(testNormalMemberId.getValue())).willReturn(userDetails);

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.linkBasicSocialAccount(testKakaoTempTokenInfoWithBasicEmail));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(errorCode);
        verify(socialIdentityRepository, never()).updateSocialLinkedAccount(any(), any());
    }

    @Test
    @DisplayName("SocialProvider와 소셜 인증 토큰이 주어졌을 때 소셜 연결 해제")
    void testUnlinkSocialAccount_givenSocialProviderAndSocialAccessToken_willUnlinkSocialAccount() {
        // given
        String socialAccessToken = "access-token";
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);

        // when
        socialIdentityController.unlinkSocialAccount(SocialProvider.KAKAO,socialAccessToken);

        // then
        verify(clientFactory).getClient(SocialProvider.KAKAO);
        verify(authClient).revokeAccess(socialAccessToken);
    }


}