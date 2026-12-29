package kr.modusplant.domains.member.adapter.helper;

import kr.modusplant.domains.member.usecase.port.repository.*;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.NotAccessibleException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import kr.modusplant.shared.library.jpa.exception.ExistsEntityException;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectCommentIdTestUtils.testActivitySubjectCommentId;
import static kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectPostIdTestUtils.testActivitySubjectPostId;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static kr.modusplant.domains.member.common.util.domain.vo.ReportIdTestUtils.testReportId;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.*;
import static kr.modusplant.shared.kernel.common.util.NicknameTestUtils.testNormalUserNickname;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class MemberValidationHelperTest {
    private final MemberRepository memberRepository = Mockito.mock(MemberRepository.class);
    private final MemberProfileRepository memberProfileRepository = Mockito.mock(MemberProfileRepository.class);
    private final ReportRepository reportRepository = Mockito.mock(ReportRepository.class);
    private final ActivitySubjectPostRepository activitySubjectPostRepository = Mockito.mock(ActivitySubjectPostRepository.class);
    private final ActivitySubjectCommentRepository activitySubjectCommentRepository = Mockito.mock(ActivitySubjectCommentRepository.class);
    private final MemberValidationHelper memberValidationHelper =
            new MemberValidationHelper(memberRepository, memberProfileRepository, reportRepository, activitySubjectPostRepository, activitySubjectCommentRepository);

    @Nested
    @DisplayName("회원의 존재 여부 검증")
    class ValidateIfMemberExistsTest {
        @Test
        @DisplayName("회원이 존재할 때 존재 검증 활동 수행")
        void testValidateIfMemberExists_givenExistedMember_willProcessAction() {
            // given & when
            given(memberRepository.isIdExist(testMemberId)).willReturn(true);

            // then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfMemberExists(testMemberId));
        }

        @Test
        @DisplayName("회원이 존재하지 않을 때 예외 반환")
        void testValidateIfMemberExists_givenNotFoundMember_willThrowException() {
            // given
            given(memberRepository.isIdExist(testMemberId)).willReturn(false);

            // when
            NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> memberValidationHelper.validateIfMemberExists(testMemberId));
            
            // then
            assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
        }
    }

    @Nested
    @DisplayName("회원의 관리자 역할 검증")
    class ValidateIfMemberIsAdminTest {
        @Test
        @DisplayName("회원이 관리자일 때 역할 검증 활동 수행")
        void testValidateIfMemberIsAdmin_givenAdminMember_willProcessAction() {
            // given
            given(memberRepository.getRole(testMemberId)).willReturn(Role.ADMIN);

            // when & then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfMemberIsAdmin(testMemberId));
        }

        @Test
        @DisplayName("회원이 관리자가 아닐 때 예외 반환")
        void testValidateIfMemberIsAdmin_givenNonAdminMember_willThrowException() {
            // given
            given(memberRepository.getRole(testMemberId)).willReturn(Role.USER);

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberValidationHelper.validateIfMemberIsAdmin(testMemberId));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.ADMIN_ROLE_REQUIRED_TO_ACCESS);
        }
    }

    @Nested
    @DisplayName("회원 프로필의 존재 여부 검증")
    class ValidateIfMemberProfileExistsTest {
        @Test
        @DisplayName("회원 프로필이 존재할 때 존재 검증 활동 수행")
        void testValidateIfMemberProfileExists_givenExistedProfile_willProcessAction() {
            // given & when
            given(memberProfileRepository.isIdExist(testMemberId)).willReturn(true);

            // then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfMemberProfileExists(testMemberId));
        }

        @Test
        @DisplayName("회원 프로필이 존재하지 않을 때 예외 반환")
        void testValidateIfMemberProfileExists_givenNotFoundProfile_willThrowException() {
            // given
            given(memberProfileRepository.isIdExist(testMemberId)).willReturn(false);

            // when
            NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> memberValidationHelper.validateIfMemberProfileExists(testMemberId));

            // then
            assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_PROFILE);
        }
    }

    @Nested
    @DisplayName("타겟 게시글의 삭제 여부 검증")
    class ValidateIfActivitySubjectPostIsNotDeletedTest {
        @Test
        @DisplayName("타겟 게시글이 삭제되지 않았을 때 삭제 검증 활동 수행")
        void testValidateIfActivitySubjectPostIsNotDeleted_givenUndeletedPost_willProcessAction() {
            // given
            given(activitySubjectPostRepository.isDeleted(testActivitySubjectPostId)).willReturn(false);

            // when & then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(testActivitySubjectPostId));
        }

        @Test
        @DisplayName("타겟 게시글이 삭제되었을 때 예외 반환")
        void testValidateIfActivitySubjectPostIsNotDeleted_givenDeletedPost_willThrowException() {
            // given
            given(activitySubjectPostRepository.isDeleted(testActivitySubjectPostId)).willReturn(true);

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(testActivitySubjectPostId));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        }
    }

    @Nested
    @DisplayName("회원의 게시글 작성 여부 검증")
    class ValidateIfMemberWrotePostTest {
        @Test
        @DisplayName("회원이 게시글을 작성했을 때 작성 검증 활동 수행")
        void testValidateIfMemberWrotePost_givenWriter_willProcessAction() {
            // given
            given(activitySubjectPostRepository.isWrittenByMember(testMemberId, testActivitySubjectPostId)).willReturn(true);

            // when & then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfMemberWrotePost(testMemberId, testActivitySubjectPostId));
        }

        @Test
        @DisplayName("회원이 게시글을 작성하지 않았을 때 예외 반환")
        void testValidateIfMemberWrotePost_givenNotWriter_willThrowException() {
            // given
            given(activitySubjectPostRepository.isWrittenByMember(testMemberId, testActivitySubjectPostId)).willReturn(false);

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberValidationHelper.validateIfMemberWrotePost(testMemberId, testActivitySubjectPostId));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_CHOICE);
        }
    }

    @Nested
    @DisplayName("닉네임의 중복 여부 검증")
    class ValidateIfNicknameNotDuplicatedTest {
        @Test
        @DisplayName("닉네임이 이미 존재할 때 예외 반환")
        void testValidateIfNicknameNotDuplicated_givenExistedNickname_willThrowException() {
            // given
            given(memberRepository.isNicknameExist(testNormalUserNickname)).willReturn(true);

            // when
            ExistsEntityException existsEntityException = assertThrows(ExistsEntityException.class, () -> memberValidationHelper.validateIfNicknameNotDuplicated(testNormalUserNickname));

            // then
            assertThat(existsEntityException.getErrorCode()).isEqualTo(KernelErrorCode.EXISTS_NICKNAME);
        }

        @Test
        @DisplayName("닉네임이 존재하지 않을 때 중복 검증 활동 수행")
        void testValidateIfNicknameNotDuplicated_givenNotFoundNickname_willProcessAction() {
            // given & when
            given(memberRepository.isNicknameExist(testNormalUserNickname)).willReturn(false);

            // then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfNicknameNotDuplicated(testNormalUserNickname));
        }
    }

    @Nested
    @DisplayName("타겟 게시글의 존재 여부 검증")
    class ValidateIfActivitySubjectPostExistsTest {
        @Test
        @DisplayName("타겟 게시글이 존재할 때 존재 검증 활동 수행")
        void testValidateIfActivitySubjectPostExists_givenExistedActivitySubjectPost_willProcessAction() {
            // given & when
            given(activitySubjectPostRepository.isIdExist(testActivitySubjectPostId)).willReturn(true);

            // then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfActivitySubjectPostExists(testActivitySubjectPostId));
        }

        @Test
        @DisplayName("타겟 게시글이 존재하지 않을 때 예외 반환")
        void testValidateIfActivitySubjectPostExists_givenNotFoundActivitySubjectPost_willThrowException() {
            // given
            given(activitySubjectPostRepository.isIdExist(testActivitySubjectPostId)).willReturn(false);

            // when
            NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> memberValidationHelper.validateIfActivitySubjectPostExists(testActivitySubjectPostId));

            // then
            assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID);
        }
    }

    @Nested
    @DisplayName("타겟 댓글의 존재 여부 검증")
    class ValidateIfActivitySubjectCommentExistsTest {
        @Test
        @DisplayName("타겟 댓글이 존재할 때 존재 검증 활동 수행")
        void testValidateIfActivitySubjectCommentExists_givenExistedComment_willProcessAction() {
            // given & when
            given(activitySubjectCommentRepository.isIdExist(testActivitySubjectCommentId)).willReturn(true);

            // then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfActivitySubjectCommentExists(testActivitySubjectCommentId));
        }

        @Test
        @DisplayName("타겟 댓글이 존재하지 않을 때 예외 반환")
        void testValidateIfActivitySubjectCommentExists_givenNotFoundComment_willThrowException() {
            // given
            given(activitySubjectCommentRepository.isIdExist(testActivitySubjectCommentId)).willReturn(false);

            // when
            NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> memberValidationHelper.validateIfActivitySubjectCommentExists(testActivitySubjectCommentId));

            // then
            assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_COMMENT_ID);
        }
    }

    @Nested
    @DisplayName("보고서의 존재 여부 검증")
    class ValidateIfReportExistsTest {
        @Test
        @DisplayName("보고서가 존재할 때 존재 검증 활동 수행")
        void testValidateIfReportExists_givenExistedReport_willProcessAction() {
            // given & when
            given(reportRepository.isIdExistInProposalOrBugReport(testReportId)).willReturn(true);

            // then
            assertDoesNotThrow(() -> memberValidationHelper.validateIfReportExists(testReportId));
        }

        @Test
        @DisplayName("보고서가 존재하지 않을 때 예외 반환")
        void testValidateIfReportExists_givenNotFoundReport_willThrowException() {
            // given
            given(reportRepository.isIdExistInProposalOrBugReport(testReportId)).willReturn(false);

            // when
            NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                    () -> memberValidationHelper.validateIfReportExists(testReportId));

            // then
            assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_REPORT_ID);
        }
    }
}