package kr.modusplant.infrastructure.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.infrastructure.jwt.dto.TokenPair;
import kr.modusplant.infrastructure.jwt.provider.JwtCookieProvider;
import kr.modusplant.infrastructure.jwt.service.TokenService;
import kr.modusplant.infrastructure.security.exception.AccountStateException;
import kr.modusplant.infrastructure.security.models.DefaultUserDetails;
import kr.modusplant.infrastructure.security.util.SecurityResponseUtils;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.enums.GeneralSuccessCode;
import kr.modusplant.shared.framework.jackson.http.response.DataResponse;
import kr.modusplant.shared.framework.jpa.exception.enums.EntityErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
public class WriteResponseLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final MemberJpaRepository memberRepository;
    private final TokenService tokenService;
    private final JwtCookieProvider cookieProvider;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        DefaultUserDetails currentMember = (DefaultUserDetails) authentication.getPrincipal();

        Role currentMemberRole = getRole(currentMember);

        TokenPair loginTokenPair = transactionTemplate.execute(status -> {
            TokenPair issuedTokenPair = tokenService.issueToken(
                    currentMember.getUuid(), currentMember.getNickname(), currentMember.getEmail(), currentMemberRole);
            updateMemberLoggedInAt(currentMember.getUuid());
            return issuedTokenPair;
        });

        SecurityResponseUtils.writeResponse(
                response, GeneralSuccessCode.GENERIC_SUCCESS.getHttpStatus(),
                objectMapper.writeValueAsString(DataResponse
                        .ok(Map.of("accessToken", loginTokenPair.accessToken())))
        );
        response.setHeader(HttpHeaders.SET_COOKIE,
                cookieProvider.generateRefreshTokenCookieAsString(loginTokenPair.refreshToken()));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    private Role getRole(DefaultUserDetails currentUserDetails) {
        GrantedAuthority role = currentUserDetails.getAuthorities().stream()
                .filter(auth -> auth.getAuthority().startsWith("ROLE_"))
                .findFirst().orElseThrow(() -> new AccountStateException(EntityErrorCode.NOT_FOUND_MEMBER_ROLE));

        String rawRole = role.getAuthority();

        return Role.valueOf(rawRole
                .substring(rawRole.indexOf("_") + 1)
        );
    }

    private void updateMemberLoggedInAt(UUID currentMemberUuid) {
        MemberEntity memberEntity = memberRepository.findByUuid(currentMemberUuid).orElseThrow();
        memberEntity.updateLoggedInAt(LocalDateTime.now());
        memberRepository.save(memberEntity);
    }
}
