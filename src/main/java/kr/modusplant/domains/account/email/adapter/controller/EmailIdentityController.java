package kr.modusplant.domains.account.email.adapter.controller;

import kr.modusplant.domains.account.email.adapter.EmailIdentityTokenHelper;
import kr.modusplant.domains.account.email.domain.exception.enums.EmailIdentityErrorCode;
import kr.modusplant.domains.account.email.usecase.enums.EmailType;
import kr.modusplant.domains.account.email.usecase.port.gateway.CallEmailSendApiGateway;
import kr.modusplant.domains.account.email.usecase.port.repository.EmailIdentityRepository;
import kr.modusplant.domains.account.email.usecase.request.EmailIdentityRequest;
import kr.modusplant.domains.account.email.usecase.request.EmailValidationRequest;
import kr.modusplant.domains.account.email.usecase.request.InputValidationRequest;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.supers.ErrorCode;
import kr.modusplant.shared.framework.jpa.exception.ExistsEntityException;
import kr.modusplant.shared.framework.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.framework.redis.RedisHelper;
import kr.modusplant.shared.framework.redis.RedisKeys;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Password;
import kr.modusplant.shared.persistence.constant.TableName;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.domains.account.email.domain.exception.enums.EmailIdentityErrorCode.*;
import static kr.modusplant.infrastructure.jwt.enums.TokenScope.RESET_PASSWORD_INPUT;

@Slf4j
@RequiredArgsConstructor
@Service
public class EmailIdentityController {

    private final EmailIdentityTokenHelper tokenHelper;
    private final RedisHelper redisHelper;
    private final CallEmailSendApiGateway apiGateway;
    private final EmailIdentityRepository repository;

    private static final String RESET_PASSWORD_PREFIX = "auth:reset-password:email:";      // 비밀번호 재설정 key prefix

    public String sendAuthCodeEmail(EmailIdentityRequest request) {
        String email = request.email();

        Optional<AuthProvider> authProvider = repository.findProviderByEmail(Email.create(email));
        if(authProvider.isPresent()) {
            AuthProvider provider = authProvider.get();
            ErrorCode errorCode = switch (provider) {
                case GOOGLE -> ALREADY_REGISTERED_GOOGLE_EMAIL;
                case KAKAO -> ALREADY_REGISTERED_KAKAO_EMAIL;
                case BASIC -> ALREADY_REGISTERED_BASIC_EMAIL;
                case BASIC_GOOGLE -> ALREADY_REGISTERED_BASIC_GOOGLE_EMAIL;
                case BASIC_KAKAO -> ALREADY_REGISTERED_BASIC_KAKAO_EMAIL;
            };
            throw new ExistsEntityException(errorCode, TableName.SITE_MEMBER_AUTH);
        }

        String verificationCode = tokenHelper.generateVerifyCode();
        apiGateway.execute(request.email(), verificationCode, EmailType.AUTHENTICATION_CODE_EMAIL);
        return tokenHelper.generateAuthCodeToken(email, verificationCode);
    }

    public void verifyAuthCodeEmail(EmailValidationRequest request, String emailIdentityToken) {
        tokenHelper.validateAuthCodeToken(request, emailIdentityToken);
    }

    public void sendResetPasswordEmail(EmailIdentityRequest request) {
        String email = request.email();

        if (!repository.existsByEmailAndProvider(Email.create(email), AuthProvider.BASIC)) {
            throw new NotFoundEntityException(EmailIdentityErrorCode.MEMBER_NOT_FOUND_WITH_EMAIL, "email");
        }

        UUID uuid = UUID.randomUUID();
        String stringUuid = String.valueOf(uuid);
        String redisKey = RedisKeys.generateRedisKeyWithLowerCase(RESET_PASSWORD_PREFIX, stringUuid);
        redisHelper.setString(redisKey, email, Duration.ofMinutes(5));

        apiGateway.execute(email, stringUuid, EmailType.RESET_PASSWORD_EMAIL);
    }

    /**
     * 비밀번호 재설정 토큰(UUID) 검증
     * - 쿠키/JWT 의존성 없이 UUID 검증
     * - 프론트엔드에서 호출하여 토큰 유효성 확인 후 비밀번호 재설정 진행
     */
    public String verifyResetPasswordEmail(UUID uuid) {
        String stringUuid = String.valueOf(uuid);
        String redisKey = RedisKeys.generateRedisKeyWithLowerCase(RESET_PASSWORD_PREFIX, stringUuid);
        String storedEmail = redisHelper.getString(redisKey)
                .orElseThrow(() -> new InvalidValueException(EmailIdentityErrorCode.INVALID_EMAIL_VERIFY_LINK, "redisKey"));
        return tokenHelper.generateResetPasswordToken(storedEmail, stringUuid, RESET_PASSWORD_INPUT);
    }

    public void verifyResetPasswordInput(InputValidationRequest request, String emailIdentityToken) {
        tokenHelper.validateResetPasswordInputToken(emailIdentityToken);
        String email = tokenHelper.getClaims(emailIdentityToken).get("email", String.class);
        String uuid = tokenHelper.getClaims(emailIdentityToken).get("uuid", String.class);
        String password = request.password();
        repository.updatePassword(Email.create(email), Password.create(password));
        redisHelper.delete(RedisKeys.generateRedisKeyWithLowerCase(RESET_PASSWORD_PREFIX, uuid));
    }
}
