package kr.modusplant.domains.member.usecase.response;

import kr.modusplant.domains.member.common.util.usecase.response.MemberProfilePrepareResponseTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.MEMBER_PROFILE_BASIC_USER_IMAGE_PATH;
import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.MEMBER_PROFILE_BASIC_USER_IMAGE_STORAGE_URL;
import static org.assertj.core.api.Assertions.assertThat;

class MemberProfilePrepareResponseTest implements MemberProfilePrepareResponseTestUtils {
    @Test
    @DisplayName("스토리지 URL을 마스킹한 String 반환")
    void testToString_givenStorageUrl_willReturnString() {
        // when
        String result = testMemberProfilePrepareResponse.toString();

        // then
        assertThat(result)
                .contains(MEMBER_PROFILE_BASIC_USER_IMAGE_PATH)
                .doesNotContain(MEMBER_PROFILE_BASIC_USER_IMAGE_STORAGE_URL)
                .contains("storageUrl=***");
    }
}
