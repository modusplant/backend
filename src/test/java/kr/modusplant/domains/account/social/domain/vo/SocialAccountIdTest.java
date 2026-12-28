package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.social.common.util.domain.vo.SocialAccountIdTestUtils;
import kr.modusplant.domains.account.social.domain.vo.nullobject.EmptySocialAccountId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SocialAccountIdTest implements SocialAccountIdTestUtils {
    @Test
    @DisplayName("유효한 UUID로 소셜 계정 id 생성 시 SocialAccountId 반환")
    void testCreate_givenValidUuid_willReturnSocialAccountId() {
        // when
        SocialAccountId result = SocialAccountId.create(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isNotInstanceOf(EmptySocialAccountId.class);
        assertThat(result.getValue()).isEqualTo(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("null인 UUID로 소셜 계정 id 생성 시 EmptySocialAccountId 반환")
    void testCreate_givenNull_willReturnEmptySocialAccountId() {
        assertThat(SocialAccountId.create(null)).isSameAs(EmptySocialAccountId.create());
    }

    @Test
    @DisplayName("같은 UUID의 소셜 계정 id에 대한 equals 호출로 true 반환")
    void testEquals_givenSameUuid_willReturnTrue() {
        assertEquals(testSocialAccountId, SocialAccountId.create(MEMBER_BASIC_USER_UUID));
    }

    @Test
    @DisplayName("다른 UUID의 소셜 계정 id에 대한 equals 호출로 false 반환")
    void testEquals_givenDifferentUuid_willReturnFalse() {
        assertNotEquals(testSocialAccountId, SocialAccountId.create(UUID.randomUUID()));
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스에 대한 equals 호출로 false 반환")
    void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
        //noinspection AssertBetweenInconvertibleTypes
        assertNotEquals(testSocialAccountId, MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("같은 UUID의 소셜 계정 id에 대한 hashCode 호출로 같은 해시코드 반환")
    void testHashCode_givenSameUuid_willReturnSameHashCode() {
        assertEquals(testSocialAccountId.hashCode(), SocialAccountId.create(MEMBER_BASIC_USER_UUID).hashCode());
    }
}
