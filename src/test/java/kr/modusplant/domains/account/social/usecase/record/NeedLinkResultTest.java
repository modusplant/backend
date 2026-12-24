package kr.modusplant.domains.account.social.usecase.record;

import kr.modusplant.domains.account.social.common.util.usecase.record.NeedLinkResultTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_EMAIL;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_KAKAO_USER_PROVIDER_ID;
import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN;
import static kr.modusplant.shared.util.MaskUtils.maskEmail;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeedLinkResultTest implements NeedLinkResultTestUtils {

    @Test
    @DisplayName("민감 정보를 마스킹한 String 반환")
    void testToString_givenSensitiveValues_willReturnString() {
        // when
        String result = testNeedLinkResult.toString();

        // then
        assertTrue(result.contains("email=" + maskEmail(MEMBER_AUTH_BASIC_USER_EMAIL)));
        assertFalse(result.contains(MEMBER_AUTH_BASIC_USER_EMAIL));
        assertFalse(result.contains(MEMBER_AUTH_KAKAO_USER_PROVIDER_ID));
        assertFalse(result.contains(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN));
    }
}
