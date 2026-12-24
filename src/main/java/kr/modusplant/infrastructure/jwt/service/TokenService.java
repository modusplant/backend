package kr.modusplant.infrastructure.jwt.service;


import io.jsonwebtoken.Claims;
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
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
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
import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.ACCESS;
import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.REFRESH;


@Service
@RequiredArgsConstructor
@Transactional
public class TokenService {
    private final JwtTokenProvider jwtTokenProvider;
    private final MemberJpaRepository memberJpaRepository;
    private final MemberAuthJpaRepository memberAuthJpaRepository;
    private final RefreshTokenJpaRepository refreshTokenJpaRepository;
    private final AccessTokenRedisRepository accessTokenRedisRepository;
    private final DefaultUserDetailsService defaultUserDetailsService;

    public TokenPair issueToken(UUID memberUuid, String nickname, String email, Role role) {
        if (memberUuid == null || !memberJpaRepository.existsByUuid(memberUuid)) {
            throw new NotFoundEntityException(MemberErrorCode.NOT_FOUND_MEMBER, TableName.SITE_MEMBER);
        }

        Map<String, String> claims = createClaims(nickname, email, role);
        String accessToken = jwtTokenProvider.generateAccessToken(memberUuid, claims);
        String refreshToken = jwtTokenProvider.generateRefreshToken(memberUuid);

        refreshTokenJpaRepository.save(
                RefreshTokenEntity.builder()
                        .member(memberJpaRepository.findByUuid(memberUuid).orElseThrow())
                        .refreshToken(refreshToken)
                        .expiredAt(convertToLocalDateTime(jwtTokenProvider.getExpirationFromToken(refreshToken, REFRESH)))
                        .build()
        );

        return new TokenPair(accessToken, refreshToken);
    }

    public void removeToken(String refreshToken) {
        Claims refreshTokenClaims = jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)
                .orElseThrow(InvalidTokenException::new);
        UUID memberUuid = UUID.fromString(refreshTokenClaims.getSubject());
        MemberEntity memberEntity = memberJpaRepository.findByUuid(memberUuid).orElseThrow(TokenNotFoundException::new);
        if (memberEntity.getIsWithdrawn()) {
            return;
        }
        validateNotFoundRefreshToken(refreshToken);

        RefreshTokenEntity refreshTokenEntity =
                refreshTokenJpaRepository.findByMemberAndRefreshToken(memberEntity, refreshToken)
                        .orElseThrow(TokenNotFoundException::new);

        refreshTokenJpaRepository.deleteByUuid(refreshTokenEntity.getUuid());
    }

    public TokenPair verifyAndReissueToken(String refreshToken) {
        Claims refreshTokenClaims = jwtTokenProvider.getUnexpiredClaims(refreshToken, REFRESH)
                .orElseThrow(InvalidTokenException::new);
        UUID memberUuid = UUID.fromString(refreshTokenClaims.getSubject());

        MemberEntity memberEntity = memberJpaRepository.findByUuid(memberUuid).orElseThrow(TokenNotFoundException::new);

        Optional<BusinessAuthenticationException> memberStateException =
                defaultUserDetailsService.loadUserByUuid(memberUuid).getMemberStateException();
        if (memberStateException.isPresent()) {
            throw memberStateException.get();
        }

        validateNotFoundRefreshToken(refreshToken);

        Role role = memberEntity.getRole();
        String email = memberAuthJpaRepository.findByMember(memberEntity).orElseThrow(TokenNotFoundException::new).getEmail();

        String reissuedRefreshToken = jwtTokenProvider.generateRefreshToken(memberUuid);
        refreshTokenJpaRepository.save(
                RefreshTokenEntity.builder()
                        .uuid(refreshTokenJpaRepository.findByRefreshToken(refreshToken).orElseThrow().getUuid())
                        .member(memberEntity)
                        .refreshToken(reissuedRefreshToken)
                        .expiredAt(convertToLocalDateTime(jwtTokenProvider.getExpirationFromToken(reissuedRefreshToken, REFRESH)))
                        .build()
        );

        Map<String,String> claims = createClaims(memberEntity.getNickname(), email, role);
        String accessToken = jwtTokenProvider.generateAccessToken(memberUuid, claims);

        return new TokenPair(accessToken, reissuedRefreshToken);
    }

    public void blacklistAccessToken(String accessToken) {
        Optional<Claims> accessTokenClaims = jwtTokenProvider.getUnexpiredClaims(accessToken, ACCESS);
        if (accessTokenClaims.isPresent()) {
            Instant expiration = accessTokenClaims.get().getExpiration().toInstant();
            Long expirationSeconds = Duration.between(Instant.now(), expiration).getSeconds();
            accessTokenRedisRepository.addToBlacklist(accessToken, expirationSeconds);
        }
    }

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
