package kr.modusplant.domains.account.social.adapter.helper;

import io.jsonwebtoken.Claims;
import kr.modusplant.domains.account.social.common.util.usecase.record.TempTokenInfoTestUtils;
import kr.modusplant.domains.account.social.common.util.usecase.response.SocialLoginResultTestUtils;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.record.NeedLinkResult;
import kr.modusplant.domains.account.social.usecase.record.SocialPendingResult;
import kr.modusplant.domains.account.social.usecase.record.TempTokenInfo;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.SOCIAL_TEMP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

class SocialIdentityTokenHelperTest implements TempTokenInfoTestUtils, SocialLoginResultTestUtils {
    private final JwtTokenProvider tokenProvider = Mockito.mock(JwtTokenProvider.class);
    private final SocialIdentityTokenHelper socialIdentityTokenHelper =
            new SocialIdentityTokenHelper(tokenProvider);

    @Test
    @DisplayName("임시 토큰 생성 성공")
    void testGenerateTempToken_givenTokenValue_willReturnTempToken() {
        // given
        String tempToken = "temp-token";
        SocialPendingResult pendingResult = testKakaoNeedSignupResult;
        long durationMs = 1000L;
        given(tokenProvider.generateToken(eq(SOCIAL_TEMP),anyString(),any(),anyLong())).willReturn(tempToken);

        // when
        String result = socialIdentityTokenHelper.generateTempToken(pendingResult,durationMs);

        // then
        assertThat(result).isEqualTo(tempToken);
        then(tokenProvider).should().generateToken(
                eq(SOCIAL_TEMP),
                eq(pendingResult.providerId()),
                argThat(claims ->
                        claims.get("email").equals(pendingResult.email()) &&
                                claims.get("providerId").equals(pendingResult.providerId()) &&
                                claims.get("socialProvider").equals(pendingResult.socialProvider().name()) &&
                                claims.get("socialAccessToken").equals(pendingResult.socialAccessToken()) &&
                                !claims.containsKey("memberUuid")
                ),
                eq(durationMs)
        );
    }

    @Test
    @DisplayName("연동 대기 결과로 계정 식별자를 담은 임시 토큰 생성")
    void testGenerateTempToken_givenNeedLinkResult_willReturnTempTokenWithAccountUuid() {
        // given
        String tempToken = "temp-token";
        NeedLinkResult needLinkResult = testKakaoNeedLinkResult;
        long durationMs = 1000L;
        given(tokenProvider.generateToken(eq(SOCIAL_TEMP),anyString(),any(),anyLong())).willReturn(tempToken);

        // when
        String result = socialIdentityTokenHelper.generateTempToken(needLinkResult,durationMs);

        // then
        assertThat(result).isEqualTo(tempToken);
        then(tokenProvider).should().generateToken(
                eq(SOCIAL_TEMP),
                eq(needLinkResult.providerId()),
                argThat(claims -> needLinkResult.accountUuid().toString().equals(claims.get("memberUuid"))),
                eq(durationMs)
        );
    }

    @Test
    @DisplayName("임시 토큰에서 값 추출하기")
    void testGetTempTokenInfoFromClaims_givenTempToken_willReturnTempTokenInfo() {
        // given
        TempTokenInfo tempTokenInfo = testKakaoTempTokenInfo;
        String tempToken = "temp-token";
        Claims claims = mock(Claims.class);
        given(tokenProvider.getClaimsFromToken(tempToken, SOCIAL_TEMP)).willReturn(claims);
        given(claims.get("email",String.class)).willReturn(tempTokenInfo.email());
        given(claims.get("providerId",String.class)).willReturn(tempTokenInfo.providerId());
        given(claims.get("socialProvider", String.class)).willReturn(tempTokenInfo.socialProvider().name());

        // when
        TempTokenInfo result = socialIdentityTokenHelper.getTempTokenInfoFromClaims(tempToken);

        // then
        assertThat(result.accountUuid()).isNull();
        assertEquals(result.email(), tempTokenInfo.email());
        assertEquals(result.providerId(), tempTokenInfo.providerId());
        assertEquals(result.socialProvider(), tempTokenInfo.socialProvider());
    }

    @Test
    @DisplayName("연동 대기 중인 임시 토큰에서 계정 식별자 추출하기")
    void testGetTempTokenInfoFromClaims_givenTempTokenWithAccountUuid_willReturnTempTokenInfo() {
        // given
        TempTokenInfo tempTokenInfo = testKakaoTempTokenInfoWithBasicEmail;
        String tempToken = "temp-token";
        Claims claims = mock(Claims.class);
        given(tokenProvider.getClaimsFromToken(tempToken, SOCIAL_TEMP)).willReturn(claims);
        given(claims.get("memberUuid",String.class)).willReturn(tempTokenInfo.accountUuid().toString());
        given(claims.get("email",String.class)).willReturn(tempTokenInfo.email());
        given(claims.get("providerId",String.class)).willReturn(tempTokenInfo.providerId());
        given(claims.get("socialProvider", String.class)).willReturn(tempTokenInfo.socialProvider().name());

        // when
        TempTokenInfo result = socialIdentityTokenHelper.getTempTokenInfoFromClaims(tempToken);

        // then
        assertEquals(tempTokenInfo, result);
    }

    @Test
    @DisplayName("임시 토큰에서 소셜 접근 토큰 추출하기")
    void testGetSocialAccessTokenFromClaims_givenTempToken_willReturnSocialAccessToken() {
        // given
        String tempToken = "temp-token";
        String socialAccessToken = "kakao-access-token";
        Claims claims = mock(Claims.class);
        given(tokenProvider.getClaimsFromToken(tempToken, SOCIAL_TEMP)).willReturn(claims);
        given(claims.get("socialAccessToken",String.class)).willReturn(socialAccessToken);

        // when
        String result = socialIdentityTokenHelper.getSocialAccessTokenFromClaims(tempToken);

        // then
        assertEquals(socialAccessToken, result);
    }

    @Test
    @DisplayName("임시 토큰에서 소셜 provider 추출하기")
    void testGetSocialProviderFromClaims_givenTempToken_willReturnSocialProvider() {
        // given
        String tempToken = "temp-token";
        Claims claims = mock(Claims.class);
        given(tokenProvider.getClaimsFromToken(tempToken, SOCIAL_TEMP)).willReturn(claims);
        given(claims.get("socialProvider", String.class)).willReturn(SocialProvider.KAKAO.name());

        // when
        SocialProvider result = socialIdentityTokenHelper.getSocialProviderFromClaims(tempToken);

        // then
        assertEquals(SocialProvider.KAKAO, result);

    }

}
