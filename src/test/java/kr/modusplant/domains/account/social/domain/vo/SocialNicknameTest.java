package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.social.common.util.domain.vo.SocialNicknameTestUtils;
import kr.modusplant.domains.account.social.domain.vo.nullobject.EmptySocialNickname;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_KAKAO_USER_NICKNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SocialNicknameTest implements SocialNicknameTestUtils {
    @Test
    @DisplayName("유효한 값으로 소셜 닉네임 생성 시 SocialNickname 반환")
    void testCreate_givenValidValue_willReturnSocialNickname() {
        // when
        SocialNickname result = SocialNickname.create(MEMBER_KAKAO_USER_NICKNAME);

        // then
        assertThat(result).isNotInstanceOf(EmptySocialNickname.class);
        assertThat(result.getValue()).isEqualTo(MEMBER_KAKAO_USER_NICKNAME);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("비어 있는 값으로 소셜 닉네임 생성 시 EmptySocialNickname 반환")
    void testCreate_givenBlankValue_willReturnEmptySocialNickname(String value) {
        assertThat(SocialNickname.create(value)).isSameAs(EmptySocialNickname.create());
    }

    @Test
    @DisplayName("같은 값의 소셜 닉네임에 대한 equals 호출로 true 반환")
    void testEquals_givenSameValue_willReturnTrue() {
        assertEquals(testKakaoSocialNickname, SocialNickname.create(MEMBER_KAKAO_USER_NICKNAME));
    }

    @Test
    @DisplayName("다른 값의 소셜 닉네임에 대한 equals 호출로 false 반환")
    void testEquals_givenDifferentValue_willReturnFalse() {
        assertNotEquals(testKakaoSocialNickname, testGoogleSocialNickname);
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스에 대한 equals 호출로 false 반환")
    void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
        //noinspection AssertBetweenInconvertibleTypes
        assertNotEquals(testKakaoSocialNickname, MEMBER_KAKAO_USER_NICKNAME);
    }

    @Test
    @DisplayName("같은 값의 소셜 닉네임에 대한 hashCode 호출로 같은 해시코드 반환")
    void testHashCode_givenSameValue_willReturnSameHashCode() {
        assertEquals(testKakaoSocialNickname.hashCode(), SocialNickname.create(MEMBER_KAKAO_USER_NICKNAME).hashCode());
    }
}
