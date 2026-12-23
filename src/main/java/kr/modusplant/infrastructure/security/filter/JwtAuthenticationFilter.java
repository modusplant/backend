package kr.modusplant.infrastructure.security.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.annotation.Nonnull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.modusplant.infrastructure.jwt.enums.JwtTokenType;
import kr.modusplant.infrastructure.jwt.persistence.redis.AccessTokenRedisRepository;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.infrastructure.security.exception.BadCredentialException;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.infrastructure.security.model.DefaultAuthToken;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final AccessTokenRedisRepository tokenRedisRepository;
    private final DefaultUserDetailsService defaultUserDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    @Nonnull HttpServletResponse response,
                                    @Nonnull FilterChain filterChain) throws JwtException, ServletException, IOException {

        String rawAccessToken = request.getHeader("Authorization");

        if (rawAccessToken != null) {
            Claims accessTokenClaims = evaluateAccessToken(rawAccessToken);

            DefaultUserDetails defaultUserDetails =
                    defaultUserDetailsService.loadUserByUuid(UUID.fromString(accessTokenClaims.getSubject()));
            validateMemberState(defaultUserDetails);
            DefaultAuthToken authenticatedToken =
                    new DefaultAuthToken(defaultUserDetails, defaultUserDetails.getAuthorities());

            SecurityContextHolder.getContext().setAuthentication(authenticatedToken);
        }

        filterChain.doFilter(request, response);
    }

    private Claims evaluateAccessToken(String rawAccessToken) {
        if (!rawAccessToken.startsWith("Bearer ")) {
            SecurityContextHolder.clearContext();
            throw new BadCredentialException(SecurityErrorCode.INVALID_TOKEN_FORMAT);
        }

        String accessToken = rawAccessToken.substring(7);
        Optional<Claims> accessTokenClaims = tokenProvider.getUnexpiredClaims(accessToken, JwtTokenType.ACCESS);
        if (accessTokenClaims.isEmpty()) {
            SecurityContextHolder.clearContext();
            throw new BadCredentialException(SecurityErrorCode.EXPIRED_TOKEN);
        }
        if (tokenRedisRepository.isBlacklisted(accessToken)) {
            SecurityContextHolder.clearContext();
            throw new BadCredentialException(SecurityErrorCode.BLACKLISTED_TOKEN);
        }
        return accessTokenClaims.get();
    }

    private void validateMemberState(DefaultUserDetails defaultUserDetails) {
        Optional<BusinessAuthenticationException> memberStateException = defaultUserDetails.getMemberStateException();
        if (memberStateException.isPresent()) {
            SecurityContextHolder.clearContext();
            throw memberStateException.get();
        }
    }
}
