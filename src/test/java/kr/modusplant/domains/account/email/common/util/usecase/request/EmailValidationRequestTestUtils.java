package kr.modusplant.domains.account.email.common.util.usecase.request;

import kr.modusplant.domains.account.email.usecase.request.EmailValidationRequest;

import static kr.modusplant.domains.account.email.common.constant.EmailIdentityConstant.TEST_EMAIL_IDENTITY_VERIFY_CODE;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_EMAIL;

public interface EmailValidationRequestTestUtils {
    EmailValidationRequest testEmailValidationRequest =
            new EmailValidationRequest(MEMBER_AUTH_BASIC_USER_EMAIL, TEST_EMAIL_IDENTITY_VERIFY_CODE);
}
