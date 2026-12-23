package kr.modusplant.infrastructure.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.infrastructure.jwt.model.TokenPair;
import kr.modusplant.infrastructure.jwt.provider.JwtCookieProvider;
import kr.modusplant.infrastructure.jwt.service.TokenService;
import kr.modusplant.infrastructure.security.exception.AccountStateException;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

class WriteResponseLoginSuccessHandlerTest {

    private final MemberJpaRepository memberRepository = Mockito.mock(MemberJpaRepository.class);
    private final TokenService tokenService = Mockito.mock(TokenService.class);
    private final JwtCookieProvider cookieProvider = Mockito.mock(JwtCookieProvider.class);
    private final ObjectMapper objectMapper = Mockito.mock(ObjectMapper.class);
    private final TransactionTemplate transactionTemplate = Mockito.mock(TransactionTemplate.class);
    private final WriteResponseLoginSuccessHandler handler = new WriteResponseLoginSuccessHandler(
            memberRepository, tokenService, cookieProvider, objectMapper, transactionTemplate);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        Mockito.doAnswer(invocation -> ((TransactionCallback<TokenPair>) invocation.getArgument(0))
                .doInTransaction(Mockito.mock(TransactionStatus.class))).when(transactionTemplate).execute(any());
    }

    @Test
    @DisplayName("기존 회원으로 토큰 발급 및 응답 작성 활동 수행")
    void testOnAuthenticationSuccess_givenExistingMember_willIssueTokenAndWriteResponse() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        StringWriter stringWriter = new StringWriter();
        given(response.getWriter()).willReturn(new PrintWriter(stringWriter));
        UUID memberUuid = UUID.randomUUID();
        DefaultUserDetails userDetails = DefaultUserDetails.builder()
                .email("test123@example.com")
                .uuid(memberUuid)
                .nickname("nickname")
                .provider(AuthProvider.BASIC)
                .authorities(List.of(new SimpleGrantedAuthority("USER")))
                .build();
        Authentication authentication = Mockito.mock(UsernamePasswordAuthenticationToken.class);
        given(authentication.getPrincipal()).willReturn(userDetails);
        MemberEntity member = Mockito.mock(MemberEntity.class);
        given(memberRepository.findByUuid(memberUuid)).willReturn(Optional.of(member));
        given(tokenService.issueToken(any(), any(), any(), any()))
                .willReturn(new TokenPair("access-token", "refresh-token"));
        given(cookieProvider.generateRefreshTokenCookieAsString("refresh-token")).willReturn("refreshToken=refresh-token");
        given(objectMapper.writeValueAsString(any())).willReturn("{\"data\":{\"accessToken\":\"access-token\"}}");

        // when
        handler.onAuthenticationSuccess(request, response, authentication);

        // then
        Mockito.verify(tokenService).issueToken(memberUuid, "nickname", "test123@example.com", Role.USER);
        Mockito.verify(member).updateLoggedInAt(any());
        Mockito.verify(memberRepository).save(member);
        Mockito.verify(response).setHeader(HttpHeaders.SET_COOKIE, "refreshToken=refresh-token");
    }

    @Test
    @DisplayName("ROLE 권한이 없어 예외 반환")
    void testOnAuthenticationSuccess_givenNoRoleAuthority_willThrowException() {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        UUID memberUuid = UUID.randomUUID();
        DefaultUserDetails userDetails = DefaultUserDetails.builder()
                .email("test123@example.com")
                .uuid(memberUuid)
                .nickname("nickname")
                .provider(AuthProvider.BASIC)
                .authorities(List.of())
                .build();
        Authentication authentication = Mockito.mock(UsernamePasswordAuthenticationToken.class);
        given(authentication.getPrincipal()).willReturn(userDetails);
        MemberEntity member = Mockito.mock(MemberEntity.class);
        given(memberRepository.findByUuid(memberUuid)).willReturn(Optional.of(member));

        // when & then
        assertThatThrownBy(() -> handler.onAuthenticationSuccess(request, response, authentication))
                .isInstanceOf(AccountStateException.class);
        Mockito.verify(member, Mockito.never()).updateLoggedInAt(any());
        Mockito.verify(memberRepository, Mockito.never()).save(any());
    }

    @Test
    @DisplayName("회원 정보를 찾을 수 없어 예외 반환")
    void testOnAuthenticationSuccess_givenMemberNotFound_willThrowException() {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        UUID memberUuid = UUID.randomUUID();
        DefaultUserDetails userDetails = DefaultUserDetails.builder()
                .uuid(memberUuid)
                .authorities(List.of(new SimpleGrantedAuthority("USER")))
                .build();
        Authentication authentication = Mockito.mock(UsernamePasswordAuthenticationToken.class);
        given(authentication.getPrincipal()).willReturn(userDetails);
        given(tokenService.issueToken(any(), any(), any(), any()))
                .willThrow(new NotFoundEntityException(MemberErrorCode.NOT_FOUND_MEMBER, TableName.SITE_MEMBER));

        // when & then
        assertThatThrownBy(() -> handler.onAuthenticationSuccess(request, response, authentication))
                .isInstanceOf(NotFoundEntityException.class);
        Mockito.verify(memberRepository, Mockito.never()).save(any());
    }
}
