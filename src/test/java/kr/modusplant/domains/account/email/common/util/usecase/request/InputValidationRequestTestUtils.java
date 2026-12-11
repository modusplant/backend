package kr.modusplant.domains.account.email.common.util.usecase.request;

import kr.modusplant.domains.account.email.usecase.request.InputValidationRequest;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_RAW_PW;

public interface InputValidationRequestTestUtils {
    InputValidationRequest testInputValidationRequest = new InputValidationRequest(MEMBER_AUTH_BASIC_USER_RAW_PW);
}
