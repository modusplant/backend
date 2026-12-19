package kr.modusplant.infrastructure.jwt.service;


import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import kr.modusplant.infrastructure.jwt.exception.TokenNotFoundException;
import kr.modusplant.infrastructure.jwt.model.TokenPair;
import kr.modusplant.infrastructure.jwt.persistence.jpa.entity.RefreshTokenEntity;
import kr.modusplant.infrastructure.jwt.persistence.jpa.repository.RefreshTokenJpaRepository;
import kr.modusplant.infrastructure.jwt.persistence.redis.AccessTokenRedisRepository;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.ACCESS;
import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.REFRESH;


/**
 * JWT 토큰 관리 횡단 관심사 서비스
 * <p>
 * 기능 : 토큰 생성/삭제/검증 및 갱신/블랙리스트 기능을 담당
 * 사용 방법 : 이 클래스의 public 메서드들을 직접 주입받아 사용
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TokenService {
    private final JwtTokenProvider jwtTokenProvider;
    private final MemberJpaRepository memberJpaRepository;
    private final MemberAuthJpaRepository memberAuthJpaRepository;
    private final RefreshTokenJpaRepository refreshTokenJpaRepository;
    private final AccessTokenRedisRepository accessTokenRedisRepository;

    // 토큰 생성
    public TokenPair issueToken(UUID memberUuid, String nickname, String email, Role role) {
        // memberUuid 검증
        if (memberUuid == null || !memberJpaRepository.existsByUuid(memberUuid)) {
            throw new NotFoundEntityException(MemberErrorCode.NOT_FOUND_MEMBER, TableName.SITE_MEMBER);
        }

        // accessToken , refresh token 생성
        Map<String, String> claims = createClaims(nickname, email, role);
        String accessToken = jwtTokenProvider.generateAccessToken(memberUuid, claims);
        String refreshToken = jwtTokenProvider.generateRefreshToken(memberUuid);

        // refresh token DB에 저장
        refreshTokenJpaRepository.save(
                RefreshTokenEntity.builder()
                        .member(memberJpaRepository.findByUuid(memberUuid).orElseThrow())                   // memberUuid로 member 가져오기
                        .refreshToken(refreshToken)
                        .expiredAt(convertToLocalDateTime(jwtTokenProvider.getExpirationFromToken(refreshToken, REFRESH)))
                        .build()
        );

        return new TokenPair(accessToken, refreshToken);
    }

    // 토큰 삭제
    public void removeToken(String refreshToken) {
        // 토큰 검증
        jwtTokenProvider.validateToken(refreshToken, REFRESH);
        validateNotFoundRefreshToken(refreshToken);

        // refresh token 조회
        UUID memberUuid = jwtTokenProvider.getMemberUuidFromToken(refreshToken, REFRESH);
        MemberEntity memberEntity = memberJpaRepository.findByUuid(memberUuid).orElseThrow(() -> new NotFoundEntityException(MemberErrorCode.NOT_FOUND_MEMBER, TableName.SITE_MEMBER));
        RefreshTokenEntity refreshTokenEntity = refreshTokenJpaRepository.findByMemberAndRefreshToken(memberEntity, refreshToken).orElseThrow(TokenNotFoundException::new);

        // 토큰 삭제
        refreshTokenJpaRepository.deleteByUuid(refreshTokenEntity.getUuid());
    }

    // 토큰 검증 및 재발급
    public TokenPair verifyAndReissueToken(String refreshToken) {
        // refresh token 유효성 검증
        if (!jwtTokenProvider.validateToken(refreshToken, REFRESH)) {
            throw new InvalidTokenException();
        }
        // 토큰 갱신
        // refresh token 검증
        validateNotFoundRefreshToken(refreshToken);

        // token에서 회원 정보 가져오기
        UUID memberUuid = jwtTokenProvider.getMemberUuidFromToken(refreshToken, REFRESH);

        MemberEntity memberEntity = memberJpaRepository.findByUuid(memberUuid).orElseThrow(TokenNotFoundException::new);
        Role role = memberJpaRepository.findByUuid(memberUuid).orElseThrow(TokenNotFoundException::new).getRole();
        String email = memberAuthJpaRepository.findByMember(memberEntity).orElseThrow(TokenNotFoundException::new).getEmail();      // TODO: 연동 구현 시 이메일 선택 수정 필요

        // refresh token 재발급 (RTR기법)
        String reissuedRefreshToken = jwtTokenProvider.generateRefreshToken(memberUuid);
        refreshTokenJpaRepository.save(
                RefreshTokenEntity.builder()
                        .uuid(refreshTokenJpaRepository.findByRefreshToken(refreshToken).orElseThrow().getUuid())
                        .member(memberEntity)
                        .refreshToken(reissuedRefreshToken)
                        .expiredAt(convertToLocalDateTime(jwtTokenProvider.getExpirationFromToken(reissuedRefreshToken, REFRESH)))
                        .build()
        );

        // access token 재발급
        Map<String,String> claims = createClaims(memberEntity.getNickname(), email, role);
        String accessToken = jwtTokenProvider.generateAccessToken(memberUuid, claims);

        return new TokenPair(accessToken, reissuedRefreshToken);
    }

    // access token 블랙리스트
    public void blacklistAccessToken(String accessToken) {
        if (jwtTokenProvider.validateToken(accessToken, ACCESS)) {
            Instant expiration = jwtTokenProvider.getExpirationFromToken(accessToken, ACCESS).toInstant();
            Long expirationSeconds = Duration.between(Instant.now(), expiration).getSeconds();
            accessTokenRedisRepository.addToBlacklist(accessToken, expirationSeconds);
        }
    }

    // 블랙리스트에서 access token 제거
    public void removeAccessTokenFromBlacklist(String accessToken) {
        accessTokenRedisRepository.removeFromBlacklist(accessToken);
    }

    private Map<String,String> createClaims(String nickname, String email, Role role) {
        Map<String,String> claims = new HashMap<>();
        claims.put("nickname", nickname);
        claims.put("email", email);
        claims.put("roles", role.name());
        return claims;
    }

    private void validateNotFoundRefreshToken(String refreshToken) {
        if (refreshToken == null || !refreshTokenJpaRepository.existsByRefreshToken(refreshToken)) {
            throw new TokenNotFoundException();
        }
    }

    private LocalDateTime convertToLocalDateTime(Date date) {
        return LocalDateTime.ofInstant(date.toInstant(), ZoneOffset.UTC);
    }
}
