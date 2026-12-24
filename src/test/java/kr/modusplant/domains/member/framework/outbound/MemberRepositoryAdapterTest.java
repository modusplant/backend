package kr.modusplant.domains.member.framework.outbound;

import kr.modusplant.domains.member.common.util.domain.aggregate.MemberTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberProfileEntityTestUtils;
import kr.modusplant.domains.member.domain.aggregate.Member;
import kr.modusplant.domains.member.domain.enums.MemberWithdrawReason;
import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;
import kr.modusplant.domains.member.framework.outbound.jooq.repository.ActivitySubjectPostJooqRepository;
import kr.modusplant.domains.member.framework.outbound.jooq.repository.MemberJooqRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberWithdrawEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.mapper.MemberJpaMapperImpl;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberWithdrawJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jooq.record.PostUlidAndContentRecord;
import kr.modusplant.domains.post.framework.outbound.jooq.repository.PostJooqRepository;
import kr.modusplant.shared.library.aws.task.ImagesRemoveTask;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_ROLE;
import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.MEMBER_PROFILE_BASIC_USER_IMAGE_PATH;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberWithdrawOpinionTestUtils.testMemberWithdrawOpinion;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_MEMBER_ID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_CONTENT_JSON_NODE;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.kernel.common.util.NicknameTestUtils.testNormalUserNickname;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class MemberRepositoryAdapterTest implements MemberTestUtils, MemberProfileEntityTestUtils {
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final MemberJpaMapperImpl memberJpaMapper = new MemberJpaMapperImpl();
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final MemberWithdrawJpaRepository memberWithdrawJpaRepository = Mockito.mock(MemberWithdrawJpaRepository.class);
    private final ActivitySubjectPostJooqRepository activitySubjectPostJooqRepository = Mockito.mock(ActivitySubjectPostJooqRepository.class);
    private final MemberJooqRepository memberJooqRepository = Mockito.mock(MemberJooqRepository.class);
    private final PostJooqRepository postJooqRepository = Mockito.mock(PostJooqRepository.class);
    private final MemberRepositoryAdapter memberRepositoryAdapter = new MemberRepositoryAdapter(
            eventPublisher, memberJpaMapper, memberJpaRepository, memberWithdrawJpaRepository,
            activitySubjectPostJooqRepository, memberJooqRepository, postJooqRepository);

    @Test
    @DisplayName("getById로 가용한 Member 반환(가용할 때)")
    void testGetById_givenAvailableMemberId_willReturnOptionalAvailableMember() {
        // given
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.of(createMemberBasicUserEntityWithUuid()));

        // when & then
        assertThat(memberRepositoryAdapter.getById(testMemberId)).isEqualTo(testMember);
    }

    @Test
    @DisplayName("getById로 예외 반환(가용히지 않을 때)")
    void testGetById_givenNotAvailableMemberId_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException =
                assertThrows(NotFoundEntityException.class, () -> memberRepositoryAdapter.getById(testMemberId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("getRole로 가용한 Role 반환(가용할 때)")
    void testGetRole_givenAvailableMemberId_willReturnRole() {
        // given
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.of(createMemberBasicUserEntityWithUuid()));

        // when & then
        assertThat(memberRepositoryAdapter.getRole(testMemberId)).isEqualTo(MEMBER_BASIC_USER_ROLE);
    }

    @Test
    @DisplayName("getRole로 예외 반환(가용하지 않을 때)")
    void testGetRole_givenNotAvailableMemberId_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException =
                assertThrows(NotFoundEntityException.class, () -> memberRepositoryAdapter.getRole(testMemberId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("getByNickname으로 가용한 Member 반환(가용하지 않을 때)")
    void testGetByNickname_givenNotAvailableNickname_willReturnOptionalEmptyMember() {
        // given
        given(memberJpaRepository.findByNickname(any())).willReturn(Optional.empty());

        // when & then
        assertThat(memberRepositoryAdapter.getByNickname(testNormalUserNickname)).isEqualTo(Optional.empty());
    }

    @Test
    @DisplayName("getByNickname으로 가용한 Member 반환(가용할 때)")
    void testGetByNickname_givenAvailableNickname_willReturnOptionalAvailableMember() {
        // given
        given(memberJpaRepository.findByNickname(any())).willReturn(Optional.of(createMemberBasicUserEntityWithUuid()));

        // when & then
        assertThat(memberRepositoryAdapter.getByNickname(testNormalUserNickname)).isEqualTo(Optional.of(testMember));
    }

    @Test
    @DisplayName("getByNickname으로 가용한 Member 반환(가용하지 않을 때)")
    void testGetByNickname_givenValidNickname_willReturnOptionalEmptyMember() {
        // given
        given(memberJpaRepository.findByNickname(any())).willReturn(Optional.empty());

        // when & then
        assertThat(memberRepositoryAdapter.getByNickname(testNormalUserNickname)).isEqualTo(Optional.empty());
    }

    @Test
    @DisplayName("add(Nickname nickname)로 Member 반환")
    void testAdd_givenValidNickname_willReturnMember() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntityWithUuid();
        given(memberJpaRepository.save(any())).willReturn(memberEntity);

        // when & then
        assertThat(memberRepositoryAdapter.add(testNormalUserNickname).getNickname()).isEqualTo(testNormalUserNickname);
    }

    @Test
    @DisplayName("add(MemberId memberId, Nickname nickname)로 Member 반환")
    void testAdd_givenValidMemberIdAndNickname_willReturnMember() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntityWithUuid();
        given(memberJpaRepository.save(any())).willReturn(memberEntity);

        // when & then
        Member member = memberRepositoryAdapter.add(testMemberId, testNormalUserNickname);
        assertThat(member.getMemberId()).isEqualTo(testMemberId);
        assertThat(member.getNickname()).isEqualTo(testNormalUserNickname);
    }

    @Test
    @DisplayName("isIdExist로 true 반환")
    void testIsIdExist_givenIdThatExists_willReturnTrue() {
        // given & when
        given(memberJpaRepository.existsByUuid(testMemberId.getValue())).willReturn(true);

        // when & then
        assertThat(memberRepositoryAdapter.isIdExist(testMemberId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isIdExist로 false 반환")
    void testIsIdExist_givenIdThatIsNotExist_willReturnFalse() {
        // given & when
        given(memberJpaRepository.existsByUuid(testMemberId.getValue())).willReturn(false);

        // when & then
        assertThat(memberRepositoryAdapter.isIdExist(testMemberId)).isEqualTo(false);
    }

    @Test
    @DisplayName("isNicknameExist로 true 반환")
    void testIsNicknameExist_givenNicknameThatExists_willReturnTrue() {
        // given & when
        given(memberJpaRepository.existsByNickname(testNormalUserNickname.getValue())).willReturn(true);

        // when & then
        assertThat(memberRepositoryAdapter.isNicknameExist(testNormalUserNickname)).isEqualTo(true);
    }

    @Test
    @DisplayName("isNicknameExist로 false 반환")
    void testIsNicknameExist_givenNicknameThatIsNotExist_willReturnFalse() {
        // given & when
        given(memberJpaRepository.existsByNickname(testNormalUserNickname.getValue())).willReturn(false);

        // when & then
        assertThat(memberRepositoryAdapter.isNicknameExist(testNormalUserNickname)).isEqualTo(false);
    }

    @Test
    @DisplayName("임시저장 게시글과 프로필 이미지가 있을 때 withdraw로 임시저장 게시글과 파일을 삭제하면서 회원 탈퇴")
    void testWithdraw_givenDraftPostAndProfileImage_willDeleteDraftPostAndFilesWhileWithdraw() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntityWithUuid();
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.of(memberEntity));
        given(postJooqRepository.getDraftPostUlidAndContentsByMemberId(any())).willReturn(
                List.of(new PostUlidAndContentRecord(TEST_POST_ULID, TEST_POST_CONTENT_JSON_NODE)));
        given(memberJooqRepository.getProfileImagePathByMemberId(any())).willReturn(MEMBER_PROFILE_BASIC_USER_IMAGE_PATH);
        given(memberWithdrawJpaRepository.save(any())).willReturn(createWithdrawEntity(memberEntity));

        // when
        memberRepositoryAdapter.withdraw(testMemberId, MemberWithdrawReason.UNCOMFORTABLE_TO_USE, testMemberWithdrawOpinion);

        // then
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher, times(2)).publishEvent(captor.capture());
        assertThat(captor.getAllValues()).filteredOn(MemberWithdrawEvent.class::isInstance).hasSize(1);
        assertThat(captor.getAllValues()).filteredOn(ImagesRemoveTask.class::isInstance)
                .map(ImagesRemoveTask.class::cast).singleElement()
                .satisfies(task -> assertThat(task.getImageFileKeys())
                        .hasSizeGreaterThan(1).contains(MEMBER_PROFILE_BASIC_USER_IMAGE_PATH));
        verify(activitySubjectPostJooqRepository, times(1)).deleteRelatedRecordsByPostUlids(new String[]{TEST_POST_ULID});
        verify(activitySubjectPostJooqRepository, times(1)).deleteAllByPostUlids(new String[]{TEST_POST_ULID});
        verify(memberJooqRepository, times(1)).deletePersonalRecordsByMemberId(testMemberId.getValue());
        verify(memberJooqRepository, times(1)).clearNotificationActorNicknameByMemberId(testMemberId.getValue());
    }

    @Test
    @DisplayName("임시저장 게시글과 프로필 이미지가 없을 때 withdraw로 이미지 삭제 작업을 발행하지 않으면서 회원 탈퇴")
    void testWithdraw_givenNoDraftPostAndProfileImage_willSkipPublishingImagesRemoveTaskWhileWithdraw() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntityWithUuid();
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.of(memberEntity));
        given(postJooqRepository.getDraftPostUlidAndContentsByMemberId(any())).willReturn(List.of());
        given(memberJooqRepository.getProfileImagePathByMemberId(any())).willReturn(null);
        given(memberWithdrawJpaRepository.save(any())).willReturn(createWithdrawEntity(memberEntity));

        // when
        memberRepositoryAdapter.withdraw(testMemberId, MemberWithdrawReason.UNCOMFORTABLE_TO_USE, testMemberWithdrawOpinion);

        // then
        verify(eventPublisher, never()).publishEvent(any(ImagesRemoveTask.class));
        verify(eventPublisher, times(1)).publishEvent(any(MemberWithdrawEvent.class));
        verifyNoInteractions(activitySubjectPostJooqRepository);
        verify(memberJooqRepository, times(1)).deletePersonalRecordsByMemberId(testMemberId.getValue());
        verify(memberJooqRepository, times(1)).clearNotificationActorNicknameByMemberId(testMemberId.getValue());
    }

    @Test
    @DisplayName("withdraw로 회원 행을 보존하면서 탈퇴 상태로 변경")
    void testWithdraw_givenMember_willMarkMemberAsWithdrawn() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntityWithUuid();
        MemberWithdrawEntity memberWithdrawEntity = createWithdrawEntity(memberEntity);
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.of(memberEntity));
        given(postJooqRepository.getDraftPostUlidAndContentsByMemberId(any())).willReturn(List.of());
        given(memberWithdrawJpaRepository.save(any())).willReturn(memberWithdrawEntity);

        // when
        memberRepositoryAdapter.withdraw(testMemberId, MemberWithdrawReason.UNCOMFORTABLE_TO_USE, testMemberWithdrawOpinion);

        // then
        assertThat(memberEntity.getUuid()).isEqualTo(testMemberId.getValue());
        assertThat(memberEntity.getIsActive()).isFalse();
        assertThat(memberEntity.getIsWithdrawn()).isTrue();
        assertThat(memberEntity.getWithdrawnAt()).isNotNull().isEqualTo(memberWithdrawEntity.getWithdrawnAt());
        assertThat(memberEntity.getNickname()).isNull();
    }

    @Test
    @DisplayName("가용하지 않은 회원의 식별자로 withdraw 호출 시 예외 반환")
    void testWithdraw_givenNotAvailableMemberId_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException =
                assertThrows(NotFoundEntityException.class, () -> memberRepositoryAdapter.withdraw(
                        testMemberId, MemberWithdrawReason.UNCOMFORTABLE_TO_USE, testMemberWithdrawOpinion));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
        verifyNoInteractions(eventPublisher, memberJooqRepository, memberWithdrawJpaRepository);
    }

    private MemberWithdrawEntity createWithdrawEntity(MemberEntity memberEntity) {
        MemberWithdrawEntity memberWithdrawEntity = MemberWithdrawEntity.builder()
                .member(memberEntity)
                .reason(MemberWithdrawReason.UNCOMFORTABLE_TO_USE.name())
                .opinion(testMemberWithdrawOpinion.getValue())
                .build();
        ReflectionTestUtils.setField(memberWithdrawEntity, "withdrawnAt", LocalDateTime.of(2026, 1, 1, 0, 0));
        return memberWithdrawEntity;
    }
}
