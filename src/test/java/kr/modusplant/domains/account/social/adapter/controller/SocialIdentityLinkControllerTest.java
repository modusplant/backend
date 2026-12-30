package kr.modusplant.domains.account.social.adapter.controller;

import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.common.util.domain.vo.SocialAccountProfileTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.record.SocialUserInfoTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.request.SocialAuthRequestTestUtils;
import kr.modusplant.domains.account.social.domain.exception.AlreadyRegisteredWithOtherProviderException;
import kr.modusplant.domains.account.social.domain.exception.SocialAccountConflictException;
import kr.modusplant.domains.account.social.domain.exception.SocialActionRequiredException;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClient;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClientFactory;
import kr.modusplant.domains.account.social.usecase.port.mapper.SocialIdentityMapper;
import kr.modusplant.domains.account.social.usecase.port.repository.SocialIdentityRepository;
import kr.modusplant.domains.account.social.usecase.record.SocialUserInfo;
import kr.modusplant.shared.enums.AuthProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SocialIdentityLinkControllerTest implements SocialAccountProfileTestUtils, SocialAuthRequestTestUtils, SocialUserInfoTestUtils {
    private final SocialAuthClientFactory clientFactory = mock(SocialAuthClientFactory.class);
    private final SocialIdentityRepository socialIdentityRepository = mock(SocialIdentityRepository.class);
    private final SocialIdentityMapper socialIdentityMapper = mock(SocialIdentityMapper.class);
    private final SocialIdentityLinkController socialIdentityLinkController = new SocialIdentityLinkController(
            clientFactory, socialIdentityRepository, socialIdentityMapper
    );

    private SocialAuthClient socialAuthClient;
    private SocialUserInfo kakaoUserInfo;

    @BeforeEach
    void setUp() {
        socialAuthClient = mock(SocialAuthClient.class);
        kakaoUserInfo = testKakaoSocialUserInfoWithBasicEmail;
        given(clientFactory.getClient(any())).willReturn(socialAuthClient);
    }

    @Test
    @DisplayName("소셜 provider와 code로 SocialUserInfo 반환")
    void testIssueSocialToken_givenSocialProviderAndCode_willReturnSocialUserInfo() {
        // given
        String code = testKakaoLoginRequest.code();
        given(socialAuthClient.getTokenInfo(code, false)).willReturn(kakaoUserInfo);

        // when
        SocialUserInfo result = socialIdentityLinkController.issueSocialToken(SocialProvider.KAKAO, code, false);

        // then
        assertEquals(result, kakaoUserInfo);
        verify(clientFactory).getClient(SocialProvider.KAKAO);
        verify(socialAuthClient).getTokenInfo(code, false);
    }

    @Nested
    @DisplayName("소셜 계정 연동 테스트")
    class LinkSocialAccountTests {
        @Test
        @DisplayName("일반 계정에 카카오 계정 연동 활동 수행")
        void testLinkSocialAccount_givenBasicAccountAndKakao_willProcessAction() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicSocialAccountProfile);
            given(socialIdentityMapper.toLinkedAuthProvider(SocialProvider.KAKAO)).willReturn(AuthProvider.BASIC_KAKAO);

            // when
            socialIdentityLinkController.linkSocialAccount(testNormalMemberId.getValue(), SocialProvider.KAKAO, kakaoUserInfo);

            // then
            verify(socialIdentityRepository).updateSocialLinkedAccount(testNormalMemberId, testBasicKakaoSocialCredentials);
        }

        @Test
        @DisplayName("이메일 불일치 시 예외 반환")
        void testLinkSocialAccount_givenEmailMismatch_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.linkSocialAccount(
                    testNormalMemberId.getValue(), SocialProvider.KAKAO, testKakaoSocialUserInfo)
            ).isInstanceOf(SocialAccountConflictException.class);
        }

        @Test
        @DisplayName("이미 연동된 계정으로 연동 시 예외 반환")
        void testLinkSocialAccount_givenAlreadyLinkedAccount_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicKakaoSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.linkSocialAccount(
                    testNormalMemberId.getValue(), SocialProvider.KAKAO, kakaoUserInfo
            )).isInstanceOf(SocialAccountConflictException.class);
        }

        @Test
        @DisplayName("소셜 전용 카카오 계정으로 연동 시 예외 반환")
        void testLinkSocialAccount_givenPureKakaoSocialAccount_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testKakaoAccountId)).willReturn(testKakaoSocialAccountProfileWithBasicEmail);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.linkSocialAccount(
                    testKakaoAccountId.getValue(), SocialProvider.KAKAO, kakaoUserInfo
            )).isInstanceOf(AlreadyRegisteredWithOtherProviderException.class);
        }

    }

    @Test
    @DisplayName("소셜 전용 구글 계정으로 연동 시 예외 반환")
    void testLinkSocialAccount_givenPureGoogleSocialAccount_willThrowException() {
        // given
        given(socialIdentityRepository.getSocialAccountProfileByAccountId(testGoogleAccountId))
                .willReturn(testGoogleSocialAccountProfileWithBasicEmail);

        // when & then
        assertThatThrownBy(() -> socialIdentityLinkController.linkSocialAccount(
                testGoogleAccountId.getValue(), SocialProvider.KAKAO, kakaoUserInfo
        )).isInstanceOf(AlreadyRegisteredWithOtherProviderException.class)
                .extracting("errorCode").isEqualTo(SocialIdentityErrorCode.ALREADY_REGISTERED_WITH_GOOGLE);
    }

    @Nested
    @DisplayName("소셜 계정 연동 해제 테스트")
    class UnlinkSocialAccountTests {
        @Test
        @DisplayName("연동된 카카오 계정 연동 해제 활동 수행")
        void testUnlinkSocialAccount_givenLinkedKakaoAccount_willProcessAction() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicKakaoSocialAccountProfile);

            // when
            socialIdentityLinkController.unlinkSocialAccount(testNormalMemberId.getValue(), SocialProvider.KAKAO, kakaoUserInfo);

            // then
            verify(socialAuthClient).revokeAccess(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
            verify(socialIdentityRepository).updateSocialUnlinkedAccount(testNormalMemberId);
        }

        @Test
        @DisplayName("일반 계정 연동 해제 시 예외 반환")
        void testUnlinkSocialAccount_givenBasicAccount_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.unlinkSocialAccount(
                    testNormalMemberId.getValue(), SocialProvider.KAKAO, kakaoUserInfo
            )).isInstanceOf(SocialAccountConflictException.class);
        }

        @Test
        @DisplayName("소셜 전용 계정 연동 해제 시 예외 반환")
        void testUnlinkSocialAccount_givenPureSocialAccount_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testKakaoAccountId)).willReturn(testKakaoSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.unlinkSocialAccount(
                    testKakaoAccountId.getValue(), SocialProvider.KAKAO, testKakaoSocialUserInfo
            )).isInstanceOf(SocialActionRequiredException.class);
        }

        @Test
        @DisplayName("이메일 불일치 시 예외 반환")
        void testUnlinkSocialAccount_givenEmailMismatch_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicKakaoSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.unlinkSocialAccount(
                    testNormalMemberId.getValue(), SocialProvider.KAKAO, testKakaoSocialUserInfo)
            ).isInstanceOf(SocialAccountConflictException.class);
        }

        @Test
        @DisplayName("provider 불일치 시 예외 반환")
        void testUnlinkSocialAccount_givenProviderMismatch_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicKakaoSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.unlinkSocialAccount(
                    testNormalMemberId.getValue(), SocialProvider.GOOGLE, kakaoUserInfo
            )).isInstanceOf(SocialAccountConflictException.class);
        }

    }

    @Nested
    @DisplayName("소셜 계정 삭제 테스트")
    class DeleteSocialAccountTests {
        @Test
        @DisplayName("소셜 전용 카카오 계정 탈퇴 활동 수행")
        void testDeleteSocialAccount_givenPureKakaoAccount_willProcessAction() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testKakaoAccountId)).willReturn(testKakaoSocialAccountProfile);
            // todo: deleteSocialAccount 부분 추가

            // when
            socialIdentityLinkController.deleteSocialAccount(testKakaoAccountId.getValue(), SocialProvider.KAKAO, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);

            // then
            verify(socialAuthClient).revokeAccess(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        }

        @Test
        @DisplayName("일반 계정 소셜 탈퇴 시 예외 반환")
        void testDeleteSocialAccount_givenBasicAccount_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.deleteSocialAccount(
                    testNormalMemberId.getValue(), SocialProvider.KAKAO, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN
            )).isInstanceOf(SocialAccountConflictException.class);
        }

        @Test
        @DisplayName("연동 계정 탈퇴 시 예외 반환")
        void testDeleteSocialAccount_givenLinkedAccount_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testNormalMemberId)).willReturn(testBasicKakaoSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.deleteSocialAccount(
                    testNormalMemberId.getValue(), SocialProvider.KAKAO, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN
            )).isInstanceOf(SocialActionRequiredException.class);
        }

        @Test
        @DisplayName("provider 불일치 시 예외 반환")
        void testDeleteSocialAccount_givenProviderMismatch_willThrowException() {
            // given
            given(socialIdentityRepository.getSocialAccountProfileByAccountId(testKakaoAccountId)).willReturn(testKakaoSocialAccountProfile);

            // when & then
            assertThatThrownBy(() -> socialIdentityLinkController.deleteSocialAccount(
                    testKakaoAccountId.getValue(), SocialProvider.GOOGLE, TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN
            )).isInstanceOf(SocialAccountConflictException.class);
        }

    }



}
