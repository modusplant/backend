package kr.modusplant.domains.account.email.common.util.usecase.request;

import kr.modusplant.domains.account.email.usecase.request.EmailIdentityRequest;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_EMAIL;

public interface EmailIdentityRequestTestUtils {
    EmailIdentityRequest testEmailIdentityRequest = new EmailIdentityRequest(MEMBER_AUTH_BASIC_USER_EMAIL);
}
