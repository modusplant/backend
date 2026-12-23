package kr.modusplant.infrastructure.security.component;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import kr.modusplant.domains.comment.adapter.controller.CommentController;
import kr.modusplant.domains.comment.common.util.usecase.request.CommentRegisterRequestTestUtils;
import kr.modusplant.domains.comment.common.util.usecase.response.CommentResponseTestUtils;
import kr.modusplant.domains.comment.framework.inbound.web.rest.CommentRestController;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.post.framework.inbound.web.rest.PostRestController;
import kr.modusplant.infrastructure.jwt.persistence.redis.AccessTokenRedisRepository;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.infrastructure.jwt.service.TokenService;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
import kr.modusplant.shared.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.member.common.constant.MemberConstant.*;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.ACCESS;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthorizationFlowTest implements CommentRegisterRequestTestUtils, CommentResponseTestUtils {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private final DefaultUserDetailsService userDetailsService = Mockito.mock(DefaultUserDetailsService.class);

    @MockitoBean
    private final JwtTokenProvider tokenProvider = Mockito.mock(JwtTokenProvider.class);

    @MockitoBean
    private final TokenService tokenService = Mockito.mock(TokenService.class);

    @MockitoBean
    private final AccessTokenRedisRepository tokenRedisRepository = Mockito.mock(AccessTokenRedisRepository.class);

    @MockitoBean
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);

    @MockitoBean
    private CommentRestController commentRestController;

    @MockitoBean
    private CommentController commentController;

    @MockitoBean
    private PostRestController postRestController;

    @Autowired
    private ObjectMapper objectMapper;

    private String rawAccessToken;
    private Claims accessTokenClaims;

    @BeforeEach
    void setUp() {
        rawAccessToken = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkpvaG4gRG9lIiwiaWF0IjoxNTE2MjM5MDIyfQ.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c";
        accessTokenClaims = Jwts.claims()
                .subject(MEMBER_BASIC_USER_UUID.toString())
                .add("nickname", MEMBER_BASIC_USER_NICKNAME)
                .add("roles", MEMBER_BASIC_USER_ROLE)
                .build();
        given(userDetailsService.loadUserByUuid(MEMBER_BASIC_USER_UUID)).willReturn(
                DefaultUserDetails.builder().uuid(MEMBER_BASIC_USER_UUID).isActive(true)
                        .authorities(List.of(new SimpleGrantedAuthority(MEMBER_BASIC_USER_ROLE.name()))).build());
    }

    @Test
    @DisplayName("일치하는 역할로 정상 응답 반환")
    public void testAuthorize_givenMatchingRole_willReturnOkResponse() throws Exception {
        // given
        given(tokenRedisRepository.isBlacklisted(rawAccessToken.substring(7))).willReturn(false);
        given(tokenProvider.getUnexpiredClaims(rawAccessToken.substring(7), ACCESS)).willReturn(Optional.of(accessTokenClaims));
        doNothing().when(commentController).register(testCommentRegisterRequest, MEMBER_BASIC_USER_UUID);

        // when
        mockMvc.perform(post("/api/v1/communication/comments")
                        .header("Authorization", rawAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testCommentRegisterRequest)).characterEncoding("UTF-8"))

                // then
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("불일치하는 역할로 에러 응답 반환")
    public void testAuthorize_givenMismatchingRole_willReturnErrorResponse() throws Exception {
        // given
        given(tokenRedisRepository.isBlacklisted(rawAccessToken.substring(7))).willReturn(false);
        given(tokenProvider.getUnexpiredClaims(rawAccessToken.substring(7), ACCESS)).willReturn(Optional.of(accessTokenClaims));

        // when & then
        mockMvc.perform(get("/api/admin/v1/monitor/monitor-success")
                        .header("Authorization", rawAccessToken))
                .andExpect(status().is(SecurityErrorCode.ACCESS_DENIED.getHttpStatus()))
                .andExpect(jsonPath("$.status").value(SecurityErrorCode.ACCESS_DENIED.getHttpStatus()))
                .andExpect(jsonPath("$.code").value(SecurityErrorCode.ACCESS_DENIED.getCode()))
                .andExpect(jsonPath("$.message").value(SecurityErrorCode.ACCESS_DENIED.getMessage()));
    }

    @Test
    @DisplayName("관리자 역할이 회수된 회원의 관리자 토큰으로 에러 응답 반환")
    public void testAuthorize_givenAdminClaimAndStoredUserRole_willReturnErrorResponse() throws Exception {
        // given
        Claims adminTokenClaims = Jwts.claims()
                .subject(MEMBER_BASIC_USER_UUID.toString())
                .add("roles", Role.ADMIN.name())
                .build();
        given(tokenRedisRepository.isBlacklisted(rawAccessToken.substring(7))).willReturn(false);
        given(tokenProvider.getUnexpiredClaims(rawAccessToken.substring(7), ACCESS)).willReturn(Optional.of(adminTokenClaims));

        // when & then
        mockMvc.perform(get("/api/admin/v1/monitor/monitor-success")
                        .header("Authorization", rawAccessToken))
                .andExpect(status().is(SecurityErrorCode.ACCESS_DENIED.getHttpStatus()))
                .andExpect(jsonPath("$.code").value(SecurityErrorCode.ACCESS_DENIED.getCode()));
    }

    @Test
    @DisplayName("관리자 역할이 부여된 회원의 일반 토큰으로 정상 응답 반환")
    public void testAuthorize_givenUserClaimAndStoredAdminRole_willReturnOkResponse() throws Exception {
        // given
        given(tokenRedisRepository.isBlacklisted(rawAccessToken.substring(7))).willReturn(false);
        given(tokenProvider.getUnexpiredClaims(rawAccessToken.substring(7), ACCESS)).willReturn(Optional.of(accessTokenClaims));
        given(userDetailsService.loadUserByUuid(MEMBER_BASIC_USER_UUID)).willReturn(
                DefaultUserDetails.builder().uuid(MEMBER_BASIC_USER_UUID).isActive(true)
                        .authorities(List.of(new SimpleGrantedAuthority(Role.ADMIN.name()))).build());

        // when & then
        mockMvc.perform(get("/api/admin/v1/monitor/monitor-success")
                        .header("Authorization", rawAccessToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("탈퇴한 회원의 토큰으로 공개 경로 요청 시 에러 응답 반환")
    public void testAuthorize_givenWithdrawnMemberOnPublicPath_willReturnErrorResponse() throws Exception {
        // given
        given(tokenRedisRepository.isBlacklisted(rawAccessToken.substring(7))).willReturn(false);
        given(tokenProvider.getUnexpiredClaims(rawAccessToken.substring(7), ACCESS)).willReturn(Optional.of(accessTokenClaims));
        given(userDetailsService.loadUserByUuid(MEMBER_BASIC_USER_UUID)).willReturn(
                DefaultUserDetails.builder().uuid(MEMBER_BASIC_USER_UUID).isWithdrawn(true).build());

        // when & then
        mockMvc.perform(get("/api/v1/communication/posts/" + TEST_POST_ULID)
                        .header("Authorization", rawAccessToken))
                .andExpect(status().is(SecurityErrorCode.WITHDRAWN.getHttpStatus()))
                .andExpect(jsonPath("$.status").value(SecurityErrorCode.WITHDRAWN.getHttpStatus()))
                .andExpect(jsonPath("$.code").value(SecurityErrorCode.WITHDRAWN.getCode()));
    }

    @Test
    @DisplayName("인증 정보 없이 요청 시 인증 실패 응답 반환")
    public void testAuthorize_givenNoAuthentication_willReturnErrorResponse() throws Exception {
        mockMvc.perform(post("/api/v1/communication/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testCommentRegisterRequest)).characterEncoding("UTF-8"))
                .andExpect(status().is(SecurityErrorCode.AUTHENTICATION_FAILED.getHttpStatus()))
                .andExpect(jsonPath("$.status").value(SecurityErrorCode.AUTHENTICATION_FAILED.getHttpStatus()))
                .andExpect(jsonPath("$.code").value(SecurityErrorCode.AUTHENTICATION_FAILED.getCode()))
                .andExpect(jsonPath("$.message").value(SecurityErrorCode.AUTHENTICATION_FAILED.getMessage()));
    }

    @Test
    @DisplayName("인증 정보 없이 본인 게시글 경로 요청 시 인증 실패 응답 반환")
    public void testAuthorize_givenNoAuthenticationOnOwnPostsPath_willReturnErrorResponse() throws Exception {
        mockMvc.perform(get("/api/v1/communication/posts/me"))
                .andExpect(status().is(SecurityErrorCode.AUTHENTICATION_FAILED.getHttpStatus()))
                .andExpect(jsonPath("$.code").value(SecurityErrorCode.AUTHENTICATION_FAILED.getCode()));
    }

    @Test
    @DisplayName("인증 정보 없이 ULID 게시글 경로 요청 시 정상 응답 반환")
    public void testAuthorize_givenNoAuthenticationOnPostUlidPath_willReturnOkResponse() throws Exception {
        mockMvc.perform(get("/api/v1/communication/posts/" + TEST_POST_ULID))
                .andExpect(status().isOk());
    }
}
