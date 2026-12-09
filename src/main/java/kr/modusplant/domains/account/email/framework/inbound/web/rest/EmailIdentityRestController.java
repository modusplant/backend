package kr.modusplant.domains.account.email.framework.inbound.web.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kr.modusplant.domains.account.email.adapter.controller.EmailIdentityController;
import kr.modusplant.domains.account.email.usecase.request.EmailIdentityRequest;
import kr.modusplant.domains.account.email.usecase.request.EmailValidationRequest;
import kr.modusplant.domains.account.email.usecase.request.InputValidationRequest;
import kr.modusplant.infrastructure.jwt.provider.JwtCookieProvider;
import kr.modusplant.shared.framework.jackson.http.response.DataResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.UUID;

import static kr.modusplant.infrastructure.jwt.constant.CookieName.EMAIL_IDENTITY_TOKEN_COOKIE_NAME;
import static kr.modusplant.shared.constant.Regex.REGEX_UUID;

@Tag(name = "이메일 API", description = "이메일 인증 메일 발송과 검증을 다루는 API입니다.")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
@Validated
public class EmailIdentityRestController {

    private final EmailIdentityController controller;
    private final JwtCookieProvider jwtCookieProvider;

    @Operation(summary = "인증 코드 메일 전송 API", description = "인증 코드를 포함하는 메일을 발송합니다. ")
    @PostMapping("/members/verify-email/send")
    public ResponseEntity<DataResponse<?>> sendAuthCodeEmail(
            @RequestBody @Valid EmailIdentityRequest request
    ) {
        String emailIdentityToken = controller.sendAuthCodeEmail(request);
        String cookie = jwtCookieProvider.generateEmailIdentityTokenCookieAsString(emailIdentityToken);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie).body(DataResponse.ok());
    }

    @Operation(summary = "인증 코드 메일 검증 API", description = "인증을 위해 인증 코드를 검증합니다. ")
    @PostMapping("/members/verify-email")
    public ResponseEntity<DataResponse<?>> verifyAuthCodeEmail(
            @RequestBody @Valid EmailValidationRequest request,
            @Parameter(hidden = true)
            @NotNull(message = "인증 토큰이 비어 있습니다. ")
            @CookieValue(value = EMAIL_IDENTITY_TOKEN_COOKIE_NAME, required = false) String emailIdentityToken
    ) {
        controller.verifyAuthCodeEmail(request, emailIdentityToken);

        return ResponseEntity.ok(
                DataResponse.ok(new HashMap<>() {{
                    put("hasEmailAuth", true);
                }}));
    }

    @Operation(summary = "비밀번호 재설정 메일 전송 API", description = "비밀번호 재설정 전용 하이퍼링크를 포함하는 메일을 발송합니다.")
    @PostMapping("/auth/reset-password-request/send")
    public ResponseEntity<DataResponse<?>> sendResetPasswordEmail(
            @RequestBody @Valid EmailIdentityRequest request
    ) {
        controller.sendResetPasswordEmail(request);
        return ResponseEntity.ok(DataResponse.ok());
    }

    @Operation(summary = "비밀번호 재설정 메일 검증 API", description = "UUID 토큰을 검증하고 비밀번호 재설정을 위한 인증 토큰을 발급합니다.")
    @PostMapping("/auth/reset-password-request/verify/email")
    public ResponseEntity<DataResponse<?>> verifyResetPasswordEmail(
            @Parameter(
                    description = "비밀번호를 저장하려는 회원에 대해서 발송된 링크 안에 포함된 UUID",
                    schema = @Schema(type = "string", format = "uuid", pattern = REGEX_UUID))
            @RequestParam @NotNull(message = "식별자가 비어 있습니다.") UUID uuid
    ) {
        String emailIdentityToken = controller.verifyResetPasswordEmail(uuid);
        String cookie = jwtCookieProvider.generateEmailIdentityTokenCookieAsString(emailIdentityToken);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie).body(DataResponse.ok());
    }

    @Operation(summary = "비밀번호 재설정 입력 검증 API", description = "인증성공 시 비밀번호 재설정 완료")
    @PostMapping("/auth/reset-password-request/verify/input")
    public ResponseEntity<DataResponse<?>> verifyResetPasswordInput(
            @RequestBody @Valid InputValidationRequest request,
            @Parameter(hidden = true)
            @NotNull(message = "인증 토큰이 비어 있습니다. ")
            @CookieValue(value = EMAIL_IDENTITY_TOKEN_COOKIE_NAME, required = false) String emailIdentityToken
    ) {
        controller.verifyResetPasswordInput(request, emailIdentityToken);
        String expiredCookie = jwtCookieProvider.deleteEmailIdentityTokenCookieAsString();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, expiredCookie).body(DataResponse.ok());
    }

}
