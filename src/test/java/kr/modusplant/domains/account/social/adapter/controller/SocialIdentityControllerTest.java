package kr.modusplant.domains.account.social.adapter.controller;

import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.account.social.common.util.domain.vo.AgreedTermsTestUtils;
import kr.modusplant.domains.account.social.common.util.domain.vo.SocialMemberProfileTestUtils;
import kr.modusplant.domains.account.social.common.util.domain.vo.SocialProfileTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.record.TempTokenInfoTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.request.SocialAuthRequestTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.request.SocialSignUpRequestTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.response.SocialLoginResultTestUtils;
import kr.modusplant.domains.account.social.domain.exception.AlreadyRegisteredWithOtherProviderException;
import kr.modusplant.domains.account.social.domain.exception.SocialAccountConflictException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.domain.vo.SocialCredentials;
import kr.modusplant.domains.account.social.domain.vo.SocialMemberProfile;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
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
import kr.modusplant.shared.exception.InvalidValueException;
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

class SocialIdentityControllerTest implements SocialAuthRequestTestUtils, SocialSignUpRequestTestUtils, SocialMemberProfileTestUtils, SocialProfileTestUtils,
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
    @DisplayName("최초 회원 로그인시 NeedSignupResult 반환하기")
    void testHandleSocialLogin_givenSocialProviderAndSocialAccessToken_willReturnSocialLoginResult() {
        // given
        String code = testKakaoLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code,false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO,userInfo)).willReturn(testKakaoSocialProfile);
        given(socialIdentityRepository.getSocialMemberProfileByEmail(testKakaoSocialProfile.getEmail())).willReturn(Optional.empty());

        // when
        SocialLoginResult result = socialIdentityController.handleSocialLogin(SocialProvider.KAKAO,code, false);

        // then
        assertEquals(testKakaoNeedSignupResult, result);
        assertThat(result).isInstanceOf(NeedSignupResult.class);
        verify(clientFactory).getClient(SocialProvider.KAKAO);
        verify(authClient).getTokenInfo(code, false);
        verify(userInfo).socialAccessToken();
        verify(socialIdentityMapper).toSocialProfile(SocialProvider.KAKAO,userInfo);
        verify(socialIdentityRepository).getSocialMemberProfileByEmail(testKakaoSocialProfile.getEmail());
    }

    @Test
    @DisplayName("기존 회원이고 최초 소셜 로그인 시 NeedLinkResult 반환하기")
    void testHandleSocialLogin_givenNewSocialMemberSocialProfile_willReturnNeedLinkResult() {
        // given
        String code = testKakaoLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO,userInfo)).willReturn(testKakaoSocialProfileWithBasicEmail);
        given(socialIdentityRepository.getSocialMemberProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail()))
                .willReturn(Optional.of(testBasicSocialMemberProfile));
        given(defaultUserDetailsService.loadUserByUuid(testBasicSocialMemberProfile.getAccountId().getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());

        // when
        SocialLoginResult result = socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code, false);

        // then
        assertEquals(testKakaoNeedLinkResult, result);
        assertThat(result).isInstanceOf(NeedLinkResult.class);
        verify(clientFactory).getClient(SocialProvider.KAKAO);
        verify(authClient).getTokenInfo(code, false);
        verify(userInfo).socialAccessToken();
        verify(socialIdentityMapper).toSocialProfile(SocialProvider.KAKAO,userInfo);
        verify(socialIdentityRepository).getSocialMemberProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail());
    }

    @Test
    @DisplayName("기존 다른 소셜 회원일 경우 예외 처리하기")
    void testHandleSocialLogin_givenSocialProfileWithOtherProvider_willThrowException() {
        // given
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        String code = testKakaoLoginRequest.code();
        SocialUserInfo userInfo = mock(SocialUserInfo.class);

        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO,userInfo)).willReturn(testKakaoSocialProfileWithBasicEmail);
        given(socialIdentityRepository.getSocialMemberProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail())).willReturn(Optional.of(testGoogleSocialMemberProfileWithBasicEmail));
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);

        // when & then
        assertThatThrownBy(() -> socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code,false))
                .isInstanceOf(AlreadyRegisteredWithOtherProviderException.class);
        verify(socialIdentityRepository).getSocialMemberProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail());
        verify(authClient).revokeAccess(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
    }

    @Test
    @DisplayName("기존 소셜 회원일 경우 로그인 완료하기")
    void testHandleSocialLogin_givenExistingSocialMemberSocialMemberProfile_willReturnLoginResult() {
        // given
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        String code = testGoogleLoginRequest.code();
        SocialUserInfo userInfo = mock(SocialUserInfo.class);

        given(clientFactory.getClient(SocialProvider.GOOGLE)).willReturn(authClient);
        given(authClient.getTokenInfo(code,false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.GOOGLE, userInfo)).willReturn(testGoogleSocialProfile);
        given(socialIdentityRepository.getSocialMemberProfileByEmail(testGoogleSocialProfile.getEmail())).willReturn(Optional.of(testGoogleSocialMemberProfile));
        given(defaultUserDetailsService.loadUserByUuid(testGoogleSocialMemberProfile.getAccountId().getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());
        given(socialIdentityRepository.updateLoggedInAtAndGetProfile(testGoogleSocialMemberProfile.getAccountId())).willReturn(testGoogleSocialMemberProfile);
        given(socialIdentityMapper.toLoginResult(testGoogleSocialMemberProfile)).willReturn(testGoogleLoginResult);

        // when
        SocialLoginResult result = socialIdentityController.handleSocialLogin(SocialProvider.GOOGLE, code,false);

        // then
        assertEquals(testGoogleLoginResult, result);
        assertThat(result).isInstanceOf(LoginResult.class);
        verify(socialIdentityRepository).getSocialMemberProfileByEmail(testGoogleSocialProfile.getEmail());
        verify(socialIdentityRepository).updateLoggedInAtAndGetProfile(testGoogleSocialMemberProfile.getAccountId());
        verify(socialIdentityMapper).toLoginResult(testGoogleSocialMemberProfile);
    }

    @ParameterizedTest
    @MethodSource("provideBannedAndInactiveUserDetails")
    @DisplayName("연동 대기 대상인 정지되거나 비활성인 회원의 소셜 로그인 시 예외 반환")
    void testHandleSocialLogin_givenBannedOrInactiveMemberToLink_willThrowException(DefaultUserDetails userDetails, SecurityErrorCode errorCode) {
        // given
        String code = testKakaoLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.KAKAO)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.KAKAO, userInfo)).willReturn(testKakaoSocialProfileWithBasicEmail);
        given(socialIdentityRepository.getSocialMemberProfileByEmail(testKakaoSocialProfileWithBasicEmail.getEmail())).willReturn(Optional.of(testBasicSocialMemberProfile));
        given(defaultUserDetailsService.loadUserByUuid(testBasicSocialMemberProfile.getAccountId().getValue())).willReturn(userDetails);

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code, false));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(errorCode);
        verify(authClient).revokeAccess(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
    }

    @ParameterizedTest
    @MethodSource("provideBannedAndInactiveUserDetails")
    @DisplayName("정지되거나 비활성인 소셜 회원의 소셜 로그인 시 예외 반환")
    void testHandleSocialLogin_givenBannedOrInactiveSocialMember_willThrowException(DefaultUserDetails userDetails, SecurityErrorCode errorCode) {
        // given
        String code = testGoogleLoginRequest.code();
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        given(clientFactory.getClient(SocialProvider.GOOGLE)).willReturn(authClient);
        given(authClient.getTokenInfo(code, false)).willReturn(userInfo);
        given(userInfo.socialAccessToken()).willReturn(TEST_SOCIAL_GOOGLE_SOCIAL_ACCESS_TOKEN);
        given(socialIdentityMapper.toSocialProfile(SocialProvider.GOOGLE, userInfo)).willReturn(testGoogleSocialProfile);
        given(socialIdentityRepository.getSocialMemberProfileByEmail(testGoogleSocialProfile.getEmail())).willReturn(Optional.of(testGoogleSocialMemberProfile));
        given(defaultUserDetailsService.loadUserByUuid(testGoogleSocialMemberProfile.getAccountId().getValue())).willReturn(userDetails);

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.handleSocialLogin(SocialProvider.GOOGLE, code, false));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(errorCode);
        verify(socialIdentityRepository, never()).updateLoggedInAtAndGetProfile(any());
    }

    @Test
    @DisplayName("providerid가 provider의 값이 아닌 경우 예외 발생")
    void testHandleSocialLogin_givenInvalidProviderId_willThrowException() {
        // given
        SocialAuthClient authClient = mock(SocialAuthClient.class);
        String code = testKakaoLoginRequest.code();
        SocialUserInfo userInfo = mock(SocialUserInfo.class);
        SocialMemberProfile differentProviderIdProfile = SocialMemberProfile.create(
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
        given(socialIdentityRepository.getSocialMemberProfileByEmail(any())).willReturn(Optional.of(differentProviderIdProfile));

        // when & then
        assertThatThrownBy(() -> socialIdentityController.handleSocialLogin(SocialProvider.KAKAO, code, false)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    @DisplayName("SocialSignupRequest와 TempToken이 주어졌을 때 회원가입 진행")
    void testCreateNewMember_givenSocialSignupRequestAndTempTokenInfo_willReturnLoginResult() {
        // given
        SocialSignUpRequest signUpRequest = testSocialSignUpRequest;
        TempTokenInfo tempTokenInfo = testGoogleTempTokenInfoWithBasicEmail;
        SocialMemberProfile socialMemberProfile = SocialMemberProfile.createNewMember(
                SocialCredentials.createGoogle(tempTokenInfo.providerId()),
                Email.create(tempTokenInfo.email()),Nickname.create(signUpRequest.nickname()),Role.USER);
        SocialMemberProfile newSocialMemberProfile = testGoogleSocialMemberProfileWithBasicEmail;
        given(socialIdentityRepository.getSocialMemberProfileByEmail(Email.create(tempTokenInfo.email()))).willReturn(Optional.empty());
        given(socialIdentityMapper.toSocialAuthProvider(tempTokenInfo.socialProvider())).willReturn(AuthProvider.GOOGLE);
        given(socialIdentityRepository.saveSocialMember(socialMemberProfile,signUpRequest.introduction(),testAgreedTerms)).willReturn(newSocialMemberProfile);
        given(socialIdentityMapper.toLoginResult(newSocialMemberProfile)).willReturn(testBasicSocialLoginResult);

        // when
        LoginResult result = socialIdentityController.createNewMember(signUpRequest,tempTokenInfo);

        // then
        assertThat(result).isNotNull();
        assertEquals(tempTokenInfo.email(),result.email());
        assertEquals(signUpRequest.nickname(),result.nickname());
    }

    @Test
    @DisplayName("이미 존재하는 회원이라면 예외 발생")
    void testCreateNewMember_givenExistingMember_willThrowException() {
        // given
        given(socialIdentityRepository.getSocialMemberProfileByEmail(any())).willReturn(Optional.of(testGoogleSocialMemberProfile));

        // when & then
        assertThatThrownBy(() -> socialIdentityController.createNewMember(testSocialSignUpRequest, testGoogleTempTokenInfo))
                .isInstanceOf(SocialAccountConflictException.class);
    }

    @Test
    @DisplayName("금지된 말을 포함한 닉네임으로 예외 반환")
    void testCreateNewMember_givenNicknameWithProhibitedWord_willThrowException() {
        // given
        given(socialIdentityRepository.getSocialMemberProfileByEmail(any())).willReturn(Optional.empty());
        doThrow(new kr.modusplant.shared.exception.InvalidValueException(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME, "nickname"))
                .when(nicknameValidator).validate(any());

        // when
        kr.modusplant.shared.exception.InvalidValueException exception = org.junit.jupiter.api.Assertions.assertThrows(
                kr.modusplant.shared.exception.InvalidValueException.class,
                () -> socialIdentityController.createNewMember(testSocialSignUpRequest, testGoogleTempTokenInfo));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME);
        verify(socialIdentityRepository, never()).saveSocialMember(any(), any(), any());
    }

    @Test
    @DisplayName("이미 존재하는 닉네임으로 예외 반환")
    void testCreateNewMember_givenExistingNickname_willThrowException() {
        // given
        given(socialIdentityRepository.getSocialMemberProfileByEmail(any())).willReturn(Optional.empty());
        given(socialIdentityRepository.existsByNickname(Nickname.create(testSocialSignUpRequest.nickname()))).willReturn(true);

        // when
        ExistsValueException exception = org.junit.jupiter.api.Assertions.assertThrows(ExistsValueException.class,
                () -> socialIdentityController.createNewMember(testSocialSignUpRequest, testGoogleTempTokenInfo));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(KernelErrorCode.EXISTS_NICKNAME);
        verify(socialIdentityRepository, never()).saveSocialMember(any(), any(), any());
    }

    @Test
    @DisplayName("TempToken 정보가 주어졌을 때 연동 진행")
    void testLinkBasicSocialMember_givenTempTokenInfo_willReturnLoginResult() {
        AuthProvider linkedAuthProvider = AuthProvider.BASIC_KAKAO;
        TempTokenInfo tokenInfo = testKakaoTempTokenInfoWithBasicEmail;
        SocialMemberProfile memberProfile = testBasicKakaoSocialMemberProfile;
        given(socialIdentityRepository.getSocialMemberProfileByAccountId(testNormalMemberId)).willReturn(testBasicSocialMemberProfile);
        given(defaultUserDetailsService.loadUserByUuid(testBasicSocialMemberProfile.getAccountId().getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());
        given(socialIdentityMapper.toLinkedAuthProvider(tokenInfo.socialProvider())).willReturn(linkedAuthProvider);
        given(socialIdentityRepository.updateSocialLinkedMember(testNormalMemberId,memberProfile.getSocialCredentials())).willReturn(memberProfile);
        given(socialIdentityMapper.toLoginResult(memberProfile)).willReturn(testBasicSocialLoginResult);

        // when
        LoginResult result = socialIdentityController.linkBasicSocialMember(tokenInfo);

        // then
        assertThat(result).isNotNull();
        assertEquals(result.email(),tokenInfo.email());
        assertEquals(result.nickname(),memberProfile.getNickname().getValue());
    }

    @Test
    @DisplayName("회원 식별자가 없는 TempToken 정보로 연동 시 예외 반환")
    void testLinkBasicSocialMember_givenTempTokenInfoWithoutMemberUuid_willThrowException() {
        // when & then
        assertThrows(InvalidTokenException.class,
                () -> socialIdentityController.linkBasicSocialMember(testKakaoTempTokenInfo));
        verifyNoInteractions(socialIdentityRepository);
    }

    @Test
    @DisplayName("연동 대기 중에 이메일이 바뀐 회원의 TempToken 정보로 연동 시 예외 반환")
    void testLinkBasicSocialMember_givenMemberWithChangedEmail_willThrowException() {
        // given
        SocialMemberProfile memberProfile = SocialMemberProfile.create(
                testNormalMemberId, testBasicSocialCredentials, testKakaoUserEmail, testNormalUserNickname, Role.USER);
        given(defaultUserDetailsService.loadUserByUuid(testNormalMemberId.getValue())).willReturn(DefaultUserDetails.builder().isActive(true).build());
        given(socialIdentityRepository.getSocialMemberProfileByAccountId(testNormalMemberId)).willReturn(memberProfile);

        // when
        SocialAccountConflictException exception = assertThrows(SocialAccountConflictException.class,
                () -> socialIdentityController.linkBasicSocialMember(testKakaoTempTokenInfoWithBasicEmail));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SocialIdentityErrorCode.EMAIL_MISMATCH);
        verify(socialIdentityRepository, never()).updateSocialLinkedMember(any(), any());
    }

    @Test
    @DisplayName("탈퇴한 회원의 TempToken 정보로 연동 시 같은 이메일로 재가입한 계정이 있어도 예외 반환")
    void testLinkBasicSocialMember_givenWithdrawnMember_willThrowException() {
        // given
        SocialMemberProfile rejoinedMemberProfile = SocialMemberProfile.create(
                AccountId.fromUuid(UUID.randomUUID()), testBasicSocialCredentials, testNormalUserEmail, testNormalUserNickname, Role.USER);
        given(socialIdentityRepository.getSocialMemberProfileByEmail(testNormalUserEmail)).willReturn(Optional.of(rejoinedMemberProfile));
        given(defaultUserDetailsService.loadUserByUuid(testNormalMemberId.getValue()))
                .willReturn(DefaultUserDetails.builder().isActive(true).isWithdrawn(true).build());

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.linkBasicSocialMember(testKakaoTempTokenInfoWithBasicEmail));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SecurityErrorCode.WITHDRAWN);
        verify(socialIdentityRepository, never()).updateSocialLinkedMember(any(), any());
    }

    @ParameterizedTest
    @MethodSource("provideBannedAndInactiveUserDetails")
    @DisplayName("정지되거나 비활성인 회원의 TempToken 정보로 연동 시 예외 반환")
    void testLinkBasicSocialMember_givenBannedOrInactiveMember_willThrowException(DefaultUserDetails userDetails, SecurityErrorCode errorCode) {
        // given
        given(defaultUserDetailsService.loadUserByUuid(testNormalMemberId.getValue())).willReturn(userDetails);

        // when
        BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                () -> socialIdentityController.linkBasicSocialMember(testKakaoTempTokenInfoWithBasicEmail));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(errorCode);
        verify(socialIdentityRepository, never()).updateSocialLinkedMember(any(), any());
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