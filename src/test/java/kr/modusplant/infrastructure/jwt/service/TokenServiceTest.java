package kr.modusplant.infrastructure.jwt.service;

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
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.ACCESS;
import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.REFRESH;
import static org.assertj.core.api.Assertions.assertThat;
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
    private final TokenService tokenService =
            new TokenService(jwtTokenProvider, memberJpaRepository, memberAuthJpaRepository,
                    refreshTokenJpaRepository, accessTokenRedisRepository);

    private MemberEntity memberEntity;
    private RefreshTokenEntity refreshTokenEntity;
    private UUID memberUuid;
    private String nickname;
    private String email;
    private Role role;
    private String accessToken;
    private String refreshToken;
    private Map<String, String> claims;
    private Date expiredAt;

    @BeforeEach
    void setUp() {
        memberEntity = createMemberBasicUserEntityWithUuid();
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
            given(jwtTokenProvider.validateToken(refreshToken, REFRESH)).willReturn(true);
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(true);
            given(jwtTokenProvider.getMemberUuidFromToken(refreshToken, REFRESH)).willReturn(memberUuid);
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(refreshTokenJpaRepository.findByMemberAndRefreshToken(memberEntity, refreshToken)).willReturn(Optional.of(refreshTokenEntity));

            // when
            tokenService.removeToken(refreshToken);

            // then
            verify(refreshTokenJpaRepository).deleteByUuid(refreshTokenEntity.getUuid());
        }

        @Test
        @DisplayName("존재하지 않는 refresh token으로 예외 반환")
        void testRemoveToken_givenNotExistRefreshToken_willThrowException() {
            // given
            given(jwtTokenProvider.validateToken(refreshToken, REFRESH)).willReturn(true);
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(false);

            // when
            TokenNotFoundException exception = assertThrows(TokenNotFoundException.class,
                    () -> tokenService.removeToken(refreshToken));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
            verify(jwtTokenProvider, never()).getMemberUuidFromToken(any(), any());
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
            given(jwtTokenProvider.validateToken(refreshToken, REFRESH)).willReturn(true);
            given(refreshTokenJpaRepository.existsByRefreshToken(refreshToken)).willReturn(true);
            given(jwtTokenProvider.getMemberUuidFromToken(refreshToken, REFRESH)).willReturn(memberUuid);
            given(memberJpaRepository.findByUuid(memberUuid)).willReturn(Optional.of(memberEntity));
            given(memberAuthJpaRepository.findByMember(memberEntity)).willReturn(Optional.of(memberAuthEntity));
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
        }

        @Test
        @DisplayName("유효하지 않은 refresh token으로 예외 반환")
        void testVerifyAndReissueToken_givenInvalidRefreshToken_willThrowException() {
            // given
            String invalidRefreshToken = "invalid_refresh_token";
            given(jwtTokenProvider.validateToken(invalidRefreshToken, REFRESH)).willReturn(false);

            // when
            InvalidTokenException exception = assertThrows(InvalidTokenException.class,
                    () -> tokenService.verifyAndReissueToken(invalidRefreshToken));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
            verify(jwtTokenProvider).validateToken(invalidRefreshToken, REFRESH);
        }
    }

    @Nested
    @DisplayName("blacklistAccessToken 메서드 테스트")
    class BlacklistAccessTokenTest {
        @Test
        @DisplayName("access token 블랙리스트 추가 활동 수행")
        void testBlacklistAccessToken_givenAccessToken_willAddToBlacklist() {
            // given
            given(jwtTokenProvider.validateToken(accessToken, ACCESS)).willReturn(true);
            given(jwtTokenProvider.getExpirationFromToken(accessToken, ACCESS)).willReturn(expiredAt);
            willDoNothing().given(accessTokenRedisRepository).addToBlacklist(eq(accessToken), any(Long.class));

            // when
            tokenService.blacklistAccessToken(accessToken);

            // then
            verify(accessTokenRedisRepository).addToBlacklist(eq(accessToken), any(Long.class));
        }

        @Test
        @DisplayName("유효하지 않은 access token 블랙리스트 미추가")
        void testBlacklistAccessToken_givenInvalidAccessToken_willNotAddToBlacklist() {
            // given
            given(jwtTokenProvider.validateToken(accessToken, ACCESS)).willReturn(false);

            // when
            tokenService.blacklistAccessToken(accessToken);

            // then
            verify(jwtTokenProvider).validateToken(accessToken, ACCESS);
            verify(jwtTokenProvider, never()).getExpirationFromToken(accessToken, ACCESS);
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
