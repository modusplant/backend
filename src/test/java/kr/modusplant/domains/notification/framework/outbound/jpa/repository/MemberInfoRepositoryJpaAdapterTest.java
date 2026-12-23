package kr.modusplant.domains.notification.framework.outbound.jpa.repository;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

class MemberInfoRepositoryJpaAdapterTest {
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final MemberInfoRepositoryJpaAdapter memberInfoRepositoryJpaAdapter = new MemberInfoRepositoryJpaAdapter(memberJpaRepository);

    @Test
    @DisplayName("회원 UUID로 닉네임을 조회한다")
    void testGetNicknameByUuid_givenValidUuid_willReturnNickname() {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        String nickname = "테스트회원";

        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(memberEntity.getNickname()).willReturn(nickname);

        // when
        String result = memberInfoRepositoryJpaAdapter.getNicknameByUuid(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isEqualTo(nickname);
    }

    @Test
    @DisplayName("회원이 존재하지 않으면 NotFoundEntityException이 발생한다")
    void testGetNicknameByUuid_givenNonExistentMember_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.empty());

        // when & then
        assertThrows(NotFoundEntityException.class, () ->
                memberInfoRepositoryJpaAdapter.getNicknameByUuid(UUID.randomUUID()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("회원 UUID로 탈퇴 여부 반환")
    void testIsWithdrawn_givenValidUuid_willReturnBoolean(boolean isWithdrawn) {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(memberEntity.getIsWithdrawn()).willReturn(isWithdrawn);

        // when & then
        assertThat(memberInfoRepositoryJpaAdapter.isWithdrawn(MEMBER_BASIC_USER_UUID)).isEqualTo(isWithdrawn);
    }

    @Test
    @DisplayName("존재하지 않는 회원의 탈퇴 여부 조회 시 예외 반환")
    void testIsWithdrawn_givenNonExistentMember_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.empty());

        // when & then
        assertThrows(NotFoundEntityException.class, () ->
                memberInfoRepositoryJpaAdapter.isWithdrawn(UUID.randomUUID()));
    }

}