package kr.modusplant.infrastructure.security.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.modusplant.infrastructure.jwt.persistence.redis.AccessTokenRedisRepository;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.infrastructure.security.exception.BadCredentialException;
import kr.modusplant.infrastructure.security.exception.BannedException;
import kr.modusplant.infrastructure.security.exception.InactiveException;
import kr.modusplant.infrastructure.security.exception.WithdrawnException;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.ACCESS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

class JwtAuthenticationFilterTest {

    private final JwtTokenProvider tokenProvider = Mockito.mock(JwtTokenProvider.class);
    private final AccessTokenRedisRepository tokenRedisRepository = Mockito.mock(AccessTokenRedisRepository.class);
    private final DefaultUserDetailsService defaultUserDetailsService = Mockito.mock(DefaultUserDetailsService.class);
    private final JwtAuthenticationFilter filter =
            new JwtAuthenticationFilter(tokenProvider, tokenRedisRepository, defaultUserDetailsService);

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Authorization 헤더 없이 필터 체인 진행 활동 수행")
    void testDoFilterInternal_givenNoAuthorizationHeader_willProceedWithoutAuthentication() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        given(request.getHeader("Authorization")).willReturn(null);

        // when
        filter.doFilterInternal(request, response, filterChain);

        // then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("유효한 Bearer 토큰으로 인증 정보 설정 활동 수행")
    void testDoFilterInternal_givenValidBearerToken_willSetAuthentication() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        UUID uuid = UUID.randomUUID();
        Claims claims = Mockito.mock(Claims.class);
        given(request.getHeader("Authorization")).willReturn("Bearer validToken");
        given(tokenRedisRepository.isBlacklisted("validToken")).willReturn(false);
        given(tokenProvider.getUnexpiredClaims("validToken", ACCESS)).willReturn(Optional.of(claims));
        given(claims.getSubject()).willReturn(uuid.toString());
        given(defaultUserDetailsService.loadUserByUuid(uuid))
                .willReturn(DefaultUserDetails.builder().uuid(uuid).isActive(true).build());

        // when
        filter.doFilterInternal(request, response, filterChain);

        // then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        then(tokenProvider).should(times(1)).getUnexpiredClaims("validToken", ACCESS);
        then(tokenProvider).shouldHaveNoMoreInteractions();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("토큰의 역할과 저장된 역할이 다를 때 저장된 역할로 인증 정보 설정 활동 수행")
    void testDoFilterInternal_givenRoleDifferentFromClaim_willSetStoredRole() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        UUID uuid = UUID.randomUUID();
        Claims claims = Jwts.claims().subject(uuid.toString()).add("roles", "ADMIN").build();
        DefaultUserDetails storedUserDetails = DefaultUserDetails.builder().uuid(uuid).isActive(true)
                .authorities(List.of(new SimpleGrantedAuthority("USER"))).build();
        given(request.getHeader("Authorization")).willReturn("Bearer validToken");
        given(tokenRedisRepository.isBlacklisted("validToken")).willReturn(false);
        given(tokenProvider.getUnexpiredClaims("validToken", ACCESS)).willReturn(Optional.of(claims));
        given(defaultUserDetailsService.loadUserByUuid(uuid)).willReturn(storedUserDetails);

        // when
        filter.doFilterInternal(request, response, filterChain);

        // then
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getPrincipal()).isSameAs(storedUserDetails);
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority).containsExactly("USER");
    }

    @Test
    @DisplayName("탈퇴한 회원의 토큰으로 예외 반환")
    void testDoFilterInternal_givenWithdrawnMember_willThrowException() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        UUID uuid = UUID.randomUUID();
        Claims claims = Mockito.mock(Claims.class);
        given(request.getHeader("Authorization")).willReturn("Bearer validToken");
        given(tokenRedisRepository.isBlacklisted("validToken")).willReturn(false);
        given(tokenProvider.getUnexpiredClaims("validToken", ACCESS)).willReturn(Optional.of(claims));
        given(claims.getSubject()).willReturn(uuid.toString());
        given(defaultUserDetailsService.loadUserByUuid(uuid))
                .willReturn(DefaultUserDetails.builder().uuid(uuid).isWithdrawn(true).build());

        // when & then
        assertThatThrownBy(() -> filter.doFilterInternal(request, response, filterChain))
                .isInstanceOf(WithdrawnException.class)
                .extracting("errorCode").isEqualTo(SecurityErrorCode.WITHDRAWN);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(filterChain).should(never()).doFilter(request, response);
    }

    @Test
    @DisplayName("정지된 회원의 토큰으로 예외 반환")
    void testDoFilterInternal_givenBannedMember_willThrowException() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        UUID uuid = UUID.randomUUID();
        Claims claims = Mockito.mock(Claims.class);
        given(request.getHeader("Authorization")).willReturn("Bearer validToken");
        given(tokenRedisRepository.isBlacklisted("validToken")).willReturn(false);
        given(tokenProvider.getUnexpiredClaims("validToken", ACCESS)).willReturn(Optional.of(claims));
        given(claims.getSubject()).willReturn(uuid.toString());
        given(defaultUserDetailsService.loadUserByUuid(uuid))
                .willReturn(DefaultUserDetails.builder().uuid(uuid).isActive(true).isBanned(true).build());

        // when & then
        assertThatThrownBy(() -> filter.doFilterInternal(request, response, filterChain))
                .isInstanceOf(BannedException.class)
                .extracting("errorCode").isEqualTo(SecurityErrorCode.BANNED);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(filterChain).should(never()).doFilter(request, response);
    }

    @Test
    @DisplayName("비활성인 회원의 토큰으로 예외 반환")
    void testDoFilterInternal_givenInactiveMember_willThrowException() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        UUID uuid = UUID.randomUUID();
        Claims claims = Mockito.mock(Claims.class);
        given(request.getHeader("Authorization")).willReturn("Bearer validToken");
        given(tokenRedisRepository.isBlacklisted("validToken")).willReturn(false);
        given(tokenProvider.getUnexpiredClaims("validToken", ACCESS)).willReturn(Optional.of(claims));
        given(claims.getSubject()).willReturn(uuid.toString());
        given(defaultUserDetailsService.loadUserByUuid(uuid))
                .willReturn(DefaultUserDetails.builder().uuid(uuid).isActive(false).build());

        // when & then
        assertThatThrownBy(() -> filter.doFilterInternal(request, response, filterChain))
                .isInstanceOf(InactiveException.class)
                .extracting("errorCode").isEqualTo(SecurityErrorCode.INACTIVE);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(filterChain).should(never()).doFilter(request, response);
    }

    @Test
    @DisplayName("Bearer 접두사가 없는 토큰으로 예외 반환")
    void testDoFilterInternal_givenMalformedBearerPrefix_willThrowException() {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        given(request.getHeader("Authorization")).willReturn("InvalidPrefix token");

        // when & then
        assertThatThrownBy(() -> filter.doFilterInternal(request, response, filterChain))
                .isInstanceOf(BadCredentialException.class)
                .extracting("errorCode").isEqualTo(SecurityErrorCode.INVALID_TOKEN_FORMAT);
    }

    @Test
    @DisplayName("만료된 토큰으로 예외 반환")
    void testDoFilterInternal_givenExpiredToken_willThrowException() {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        given(request.getHeader("Authorization")).willReturn("Bearer expiredToken");
        given(tokenProvider.getUnexpiredClaims("expiredToken", ACCESS)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> filter.doFilterInternal(request, response, filterChain))
                .isInstanceOf(BadCredentialException.class)
                .extracting("errorCode").isEqualTo(SecurityErrorCode.EXPIRED_TOKEN);
    }

    @Test
    @DisplayName("블랙리스트에 등록된 토큰으로 예외 반환")
    void testDoFilterInternal_givenBlacklistedToken_willThrowException() {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        given(request.getHeader("Authorization")).willReturn("Bearer blacklistedToken");
        given(tokenProvider.getUnexpiredClaims("blacklistedToken", ACCESS)).willReturn(Optional.of(Mockito.mock(Claims.class)));
        given(tokenRedisRepository.isBlacklisted("blacklistedToken")).willReturn(true);

        // when & then
        assertThatThrownBy(() -> filter.doFilterInternal(request, response, filterChain))
                .isInstanceOf(BadCredentialException.class)
                .extracting("errorCode").isEqualTo(SecurityErrorCode.BLACKLISTED_TOKEN);
    }
}
