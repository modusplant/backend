package kr.modusplant.infrastructure.jwt.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import kr.modusplant.domains.account.identity.common.util.framework.outbound.jpa.entity.MemberAuthEntityTestUtils;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.entity.MemberAuthEntity;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberEntityTestUtils;
import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.infrastructure.jwt.common.util.entity.RefreshTokenEntityTestUtils;
import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import kr.modusplant.infrastructure.jwt.exception.TokenNotFoundException;
import kr.modusplant.infrastructure.jwt.exception.enums.AuthTokenErrorCode;
import kr.modusplant.infrastructure.jwt.model.TokenPair;
import kr.modusplant.infrastructure.jwt.persistence.jpa.entity.RefreshTokenEntity;
import kr.modusplant.infrastructure.jwt.persistence.jpa.repository.RefreshTokenJpaRepository;
import kr.modusplant.infrastructure.jwt.persistence.redis.AccessTokenRedisRepository;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.ACCESS;
import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.REFRESH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class TokenServiceTest implements MemberEntityTestUtils, MemberAuthEntityTestUtils, RefreshTokenEntityTestUtils {
    private final JwtTokenProvider jwtTokenProvider = Mockito.mock(JwtTokenProvider.class);
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final MemberAuthJpaRepository memberAuthJpaRepository = Mockito.mock(MemberAuthJpaRepository.class);
    private final RefreshTokenJpaRepository refreshTokenJpaRepository = Mockito.mock(RefreshTokenJpaRepository.class);
    private final AccessTokenRedisRepository accessTokenRedisRepository = Mockito.mock(AccessTokenRedisRepository.class);
    private final DefaultUserDetailsService defaultUserDetailsService = Mockito.mock(DefaultUserDetailsService.class);
    private final TokenService tokenService =
            new TokenService(jwtTokenProvider, memberJpaRepository, memberAuthJpaRepository,
                    refreshTokenJpaRepository, accessTokenRedisRepository, defaultUserDetailsService);

    private MemberEntity memberEntity;
    private RefreshTokenEntity refreshTokenEntity;
    private UUID memberUuid;
    private String nickname;
    private String email;
    private Role role;
    private String accessToken;
    private String refreshToken;
    private Map<String, String> claims;
    private Claims refreshTokenClaims;
    private Date expiredAt;

    @BeforeEach
    void setUp() {
        memberEntity = MemberEntity.builder().member(createMemberBasicUserEntityWithUuid()).isWithdrawn(false).build();
        refreshTokenEntity = createRefreshTokenBasicEntityBuilder()
                .uuid(UUID.randomUUID())
                .member(memberEntity)
                .build();
        memberUuid = memberEntity.getUuid();
        nickname = memberEntity.getNickname();
        email = "test@example.com";
        role = Role.USER;
        accessToken = "access-token";
        refreshToken = refreshTokenEntity.getRefreshToken();
        claims = Map.of(
                "nickname", nickname,
                "email", email,
                "roles", role.name()
        );
        refreshTokenClaims = Jwts.claims().subject(memberUuid.toString()).build();
        expiredAt = Date.from(Instant.now().plusSeconds(3600));
    }

    @Nested
    @DisplayName("issueToken 메서드 테스트")
    class IssueTokenTest {
        @Test
        @DisplayName("회원 정보로 TokenPair 반환")
        void testIssueToken_givenMemberUuidAndNicknameAndRole_willReturnTokenPair() {
            // given
            given(memberJpaRepository.existsByUuid(memberUuid)).willReturn(true);
            given(jwtTokenProvider.generateAccessToken(memberUuid, claims)).willReturn(accessToken);
            given(jwtTokenProvider.generateRefreshToken(memberUuid)).willReturn(refreshToken);
            given(jwtTokenProvider.getExpirationFromToken(refreshToken, REFRESH)).willReturn(expiredAt);
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(refreshTokenJpaRepository.save(any(RefreshTokenEntity.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            TokenPair result = tokenService.issueToken(memberUuid, nickname, email, role);

            // then
            assertThat(result.accessToken()).isEqualTo(accessToken);
            assertThat(result.refreshToken()).isEqualTo(refreshToken);
        }

        @Test
        @DisplayName("존재하지 않는 회원으로 예외 반환")
        void testIssueToken_givenNotExistMember_willThrowException() {
            // given
            given(memberJpaRepository.existsByUuid(memberUuid)).willReturn(false);

            // when
            NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                    () -> tokenService.issueToken(memberUuid, nickname, email, Role.USER));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(MemberErrorCode.NOT_FOUND_MEMBER);
        }
    }

    @Nested
    @DisplayName("removeToken 메서드 테스트")
    class RemoveTokenTest {
        @Test
        @DisplayName("refresh token으로 token 삭제 활동 수행")
        void testRemoveToken_givenRefreshToken_willRemoveToken() {
            // given
            given(jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)).willReturn(Optional.of(refreshTokenClaims));
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(true);
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(refreshTokenJpaRepository.findByMemberAndRefreshToken(memberEntity, refreshToken)).willReturn(Optional.of(refreshTokenEntity));

            // when
            tokenService.removeToken(refreshToken);

            // then
            verify(refreshTokenJpaRepository).deleteByUuid(refreshTokenEntity.getUuid());
            verify(jwtTokenProvider, only()).getUnexpiredClaims(refreshToken, REFRESH);
        }

        @Test
        @DisplayName("만료된 refresh token으로 예외 반환")
        void testRemoveToken_givenExpiredRefreshToken_willThrowException() {
            // given
            given(jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)).willReturn(Optional.empty());

            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenService.removeToken(refreshToken));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
            verify(refreshTokenJpaRepository, never()).deleteByUuid(any());
        }

        @Test
        @DisplayName("존재하지 않는 refresh token으로 예외 반환")
        void testRemoveToken_givenNotExistRefreshToken_willThrowException() {
            // given
            given(jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)).willReturn(Optional.of(refreshTokenClaims));
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(false);

            // when
            TokenNotFoundException exception = assertThrows(TokenNotFoundException.class,
                    () -> tokenService.removeToken(refreshToken));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
            verify(refreshTokenJpaRepository, never()).deleteByUuid(any());
        }

        @Test
        @DisplayName("탈퇴한 회원의 refresh token으로 예외 없이 종료")
        void testRemoveToken_givenWithdrawnMember_willCompleteWithoutException() {
            // given
            memberEntity.withdraw(LocalDateTime.now());
            given(jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)).willReturn(Optional.of(refreshTokenClaims));
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(false);

            // when & then
            assertDoesNotThrow(() -> tokenService.removeToken(refreshToken));
            verify(refreshTokenJpaRepository, never()).deleteByUuid(any());
        }
    }

    @Nested
    @DisplayName("verifyAndReissueToken 메서드 테스트")
    class VerifyAndReissueTokenTest {
        @Test
        @DisplayName("만료 access token과 유효 refresh token으로 TokenPair 반환")
        void testVerifyAndReissueToken_givenExpiredAccessTokenAndValidRefreshToken_willReturnTokenPair() {
            // given
            String newRefreshToken = "new_refresh_token";
            String newAccessToken = "new_access_token";
            MemberAuthEntity memberAuthEntity = createMemberAuthBasicUserEntityBuilder().member(memberEntity).build();
            given(jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)).willReturn(Optional.of(refreshTokenClaims));
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(true);
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(memberAuthJpaRepository.findByMember(memberEntity)).willReturn(Optional.of(memberAuthEntity));
            given(defaultUserDetailsService.loadUserByUuid(memberUuid)).willReturn(DefaultUserDetails.builder().isActive(true).build());
            given(jwtTokenProvider.generateRefreshToken(memberUuid)).willReturn(newRefreshToken);
            given(refreshTokenJpaRepository.findByRefreshToken(refreshToken)).willReturn(Optional.of(refreshTokenEntity));
            given(jwtTokenProvider.getExpirationFromToken(newRefreshToken, REFRESH)).willReturn(expiredAt);
            given(refreshTokenJpaRepository.save(any(RefreshTokenEntity.class))).willAnswer(invocation -> invocation.getArgument(0));
            given(jwtTokenProvider.generateAccessToken(eq(memberUuid), any())).willReturn(newAccessToken);

            // when
            TokenPair result = tokenService.verifyAndReissueToken(refreshToken);

            // then
            assertThat(result.accessToken()).isEqualTo(newAccessToken);
            assertThat(result.refreshToken()).isEqualTo(newRefreshToken);
            verify(jwtTokenProvider).getUnexpiredClaims(refreshToken, REFRESH);
            verify(jwtTokenProvider, never()).getMemberUuidFromToken(refreshToken, REFRESH);
            verify(memberJpaRepository).findByUuid(memberUuid);
        }

        @Test
        @DisplayName("유효하지 않은 refresh token으로 예외 반환")
        void testVerifyAndReissueToken_givenInvalidRefreshToken_willThrowException() {
            // given
            String invalidRefreshToken = "invalid_refresh_token";
            given(jwtTokenProvider.getUnexpiredClaims(invalidRefreshToken, REFRESH)).willReturn(Optional.empty());

            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenService.verifyAndReissueToken(invalidRefreshToken));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
            verify(jwtTokenProvider).getUnexpiredClaims(invalidRefreshToken, REFRESH);
        }

        @Test
        @DisplayName("refresh token과 인증 정보가 삭제된 탈퇴 회원의 refresh token으로 예외 반환")
        void testVerifyAndReissueToken_givenWithdrawnMember_willThrowException() {
            // given
            given(jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)).willReturn(Optional.of(refreshTokenClaims));
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(false);
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(memberAuthJpaRepository.findByMember(memberEntity)).willReturn(Optional.empty());
            given(defaultUserDetailsService.loadUserByUuid(memberUuid))
                    .willReturn(DefaultUserDetails.builder().isActive(true).isWithdrawn(true).build());

            // when
            BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                    () -> tokenService.verifyAndReissueToken(refreshToken));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(SecurityErrorCode.WITHDRAWN);
            verify(refreshTokenJpaRepository, never()).save(any());
        }

        private static Stream<Arguments> provideBannedAndInactiveUserDetails() {
            return Stream.of(
                    Arguments.of(DefaultUserDetails.builder().isActive(true).isBanned(true).build(), SecurityErrorCode.BANNED),
                    Arguments.of(DefaultUserDetails.builder().isActive(false).build(), SecurityErrorCode.INACTIVE));
        }

        @ParameterizedTest
        @MethodSource("provideBannedAndInactiveUserDetails")
        @DisplayName("정지되거나 비활성인 회원의 refresh token으로 예외 반환")
        void testVerifyAndReissueToken_givenBannedOrInactiveMember_willThrowException(
                DefaultUserDetails userDetails, SecurityErrorCode errorCode) {
            // given
            MemberAuthEntity memberAuthEntity = createMemberAuthBasicUserEntityBuilder().member(memberEntity).build();
            given(jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)).willReturn(Optional.of(refreshTokenClaims));
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(true);
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(memberAuthJpaRepository.findByMember(memberEntity)).willReturn(Optional.of(memberAuthEntity));
            given(defaultUserDetailsService.loadUserByUuid(memberUuid)).willReturn(userDetails);

            // when
            BusinessAuthenticationException exception = assertThrows(BusinessAuthenticationException.class,
                    () -> tokenService.verifyAndReissueToken(refreshToken));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(errorCode);
            verify(jwtTokenProvider, never()).generateRefreshToken(any());
            verify(refreshTokenJpaRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("blacklistAccessToken 메서드 테스트")
    class BlacklistAccessTokenTest {
        @Test
        @DisplayName("access token 블랙리스트 추가 활동 수행")
        void testBlacklistAccessToken_givenAccessToken_willAddToBlacklist() {
            // given
            given(jwtTokenProvider.getUnexpiredClaims(accessToken, ACCESS))
                    .willReturn(Optional.of(Jwts.claims().expiration(expiredAt).build()));
            willDoNothing().given(accessTokenRedisRepository).addToBlacklist(eq(accessToken), any(Long.class));

            // when
            tokenService.blacklistAccessToken(accessToken);

            // then
            verify(accessTokenRedisRepository).addToBlacklist(eq(accessToken), any(Long.class));
            verify(jwtTokenProvider, only()).getUnexpiredClaims(accessToken, ACCESS);
        }

        @Test
        @DisplayName("유효하지 않은 access token 블랙리스트 미추가")
        void testBlacklistAccessToken_givenInvalidAccessToken_willNotAddToBlacklist() {
            // given
            given(jwtTokenProvider.getUnexpiredClaims(accessToken, ACCESS)).willReturn(Optional.empty());

            // when
            tokenService.blacklistAccessToken(accessToken);

            // then
            verify(jwtTokenProvider).getUnexpiredClaims(accessToken, ACCESS);
            verify(accessTokenRedisRepository, never()).addToBlacklist(eq(accessToken), any(Long.class));
        }
    }

    @Nested
    @DisplayName("removeAccessTokenFromBlacklist 메서드 테스트")
    class RemoveAccessTokenFromBlacklistTest {
        @Test
        @DisplayName("블랙리스트에서 access token 제거 활동 수행")
        void testRemoveAccessTokenFromBlacklist_givenAccessToken_willRemoveFromBlacklist() {
            // given
            willDoNothing().given(accessTokenRedisRepository).removeFromBlacklist(accessToken);

            // when
            tokenService.removeAccessTokenFromBlacklist(accessToken);

            // then
            verify(accessTokenRedisRepository).removeFromBlacklist(accessToken);
        }
    }
}
