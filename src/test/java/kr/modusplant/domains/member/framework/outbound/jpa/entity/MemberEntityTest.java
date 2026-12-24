package kr.modusplant.domains.member.framework.outbound.jpa.entity;

import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberEntityTestUtils;
import kr.modusplant.infrastructure.context.RepositoryOnlyContext;
import kr.modusplant.shared.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDateTime;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@RepositoryOnlyContext
class MemberEntityTest implements MemberEntityTestUtils {

    private final TestEntityManager entityManager;
    private MemberEntity testMemberEntity;

    @Autowired
    MemberEntityTest(TestEntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @BeforeEach
    public void beforeEach() {
        testMemberEntity = createMemberBasicUserEntityWithUuid();
    }

    @DisplayName("회원 PrePersist")
    @Test
    void prePersist() {
        // given
        MemberEntity member = MemberEntity.builder().member(createMemberBasicUserEntity()).isActive(null).isBanned(null).isWithdrawn(null).build();

        // when
        entityManager.persist(member);
        entityManager.flush();

        // then
        assertThat(member.getIsActive()).isEqualTo(true);
        assertThat(member.getIsBanned()).isEqualTo(false);
        assertThat(member.getIsWithdrawn()).isEqualTo(false);
    }

    @Test
    @DisplayName("탈퇴 여부가 있는 prePersist로 활동 수행")
    void testPrePersist_givenIsWithdrawn_willProcessAction() {
        // given
        MemberEntity member = MemberEntity.builder()
                .member(createMemberBasicUserEntity())
                .nickname(null)
                .isWithdrawn(true)
                .withdrawnAt(LocalDateTime.of(2025, 6, 1, 12, 0, 0))
                .build();

        // when
        entityManager.persistAndFlush(member);
        entityManager.refresh(member);

        // then
        assertThat(member.getIsWithdrawn()).isTrue();
    }

    @Test
    @DisplayName("빌더의 member로 모든 필드 복사")
    void testBuilderMember_givenMemberEntity_willCopyAllFields() {
        // given
        MemberEntity member = MemberEntity.builder()
                .member(createMemberBasicAdminEntityWithUuid())
                .isBanned(true)
                .isWithdrawn(true)
                .withdrawnAt(LocalDateTime.of(2025, 6, 1, 12, 0, 0))
                .build();

        // when
        MemberEntity copiedMember = MemberEntity.builder().member(member).build();

        // then
        assertThat(copiedMember.getRole()).isEqualTo(Role.ADMIN);
        assertThat(copiedMember).usingRecursiveComparison().isEqualTo(member);
    }

    @Test
    @DisplayName("withdraw로 닉네임이 없는 탈퇴 상태 저장")
    void testWithdraw_givenWithdrawnAt_willProcessAction() {
        // given
        LocalDateTime withdrawnAt = LocalDateTime.of(2025, 6, 1, 12, 0, 0);
        MemberEntity member = entityManager.persistAndFlush(createMemberBasicUserEntity());

        // when
        member.withdraw(withdrawnAt);
        entityManager.flush();
        entityManager.refresh(member);

        // then
        assertThat(member.getNickname()).isNull();
        assertThat(member.getIsActive()).isFalse();
        assertThat(member.getIsWithdrawn()).isTrue();
        assertThat(member.getWithdrawnAt()).isEqualTo(withdrawnAt);
    }

    @Test
    @DisplayName("getETagSource를 통해 ETag 소스 반환")
    void testGetETagSource_givenNothing_willReturnETagSource() {
        assertEquals(MEMBER_BASIC_USER_UUID + "-" + null, testMemberEntity.getETagSource());
    }

    @Test
    @DisplayName("같은 객체에 대한 equals 호출")
    void testEquals_givenSameObject_willReturnTrue() {
        //noinspection EqualsWithItself
        assertEquals(testMemberEntity, testMemberEntity);
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스에 대한 equals 호출")
    void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
        //noinspection AssertBetweenInconvertibleTypes
        assertNotEquals(testMemberId, testMemberEntity);
    }

    @Test
    @DisplayName("같은 타입의 인스턴스에 대한 equals 호출")
    void testEquals_givenObjectOfEqualType_willReturnFalse() {
        assertEquals(testMemberEntity, MemberEntity.builder().member(testMemberEntity).build());
    }

    @Test
    @DisplayName("같은 객체에 대한 hashcode 동일성 보장")
    void testHashCode_givenSameObject_willReturnSameHashCode() {
        assertEquals(testMemberEntity.hashCode(), testMemberEntity.hashCode());
    }
}