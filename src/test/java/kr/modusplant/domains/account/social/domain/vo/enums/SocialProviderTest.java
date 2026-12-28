package kr.modusplant.domains.account.social.domain.vo.enums;

import kr.modusplant.shared.enums.AuthProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SocialProviderTest {
    @ParameterizedTest
    @CsvSource({"KAKAO, KAKAO", "GOOGLE, GOOGLE"})
    @DisplayName("소셜 제공자로 toAuthProvider 호출 시 AuthProvider 반환")
    void testToAuthProvider_givenSocialProvider_willReturnAuthProvider(SocialProvider socialProvider, AuthProvider authProvider) {
        assertEquals(authProvider, SocialProvider.toAuthProvider(socialProvider));
    }

    @Test
    @DisplayName("null로 toAuthProvider 호출 시 null 반환")
    void testToAuthProvider_givenNull_willReturnNull() {
        assertNull(SocialProvider.toAuthProvider(null));
    }
}
