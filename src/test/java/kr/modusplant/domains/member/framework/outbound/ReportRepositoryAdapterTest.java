package kr.modusplant.domains.member.framework.outbound;

import kr.modusplant.domains.comment.framework.outbound.jpa.compositekey.CommentCompositeKey;
import kr.modusplant.domains.comment.framework.outbound.jpa.entity.CommentEntity;
import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.member.common.util.domain.aggregate.ProposalOrBugReportTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.CommentAbuseReportEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.PostAbuseReportEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.ProposalBugReportEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntityTestUtils;
import kr.modusplant.domains.member.domain.vo.ReportTime;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.CommentAbuseReportEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.PostAbuseReportEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.record.FilenameAndSrcEntityRecord;
import kr.modusplant.domains.member.framework.outbound.jpa.mapper.supers.ProposalOrBugReportArchiveJpaMapper;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.CommentAbuseReportJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.PostAbuseReportJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.ProposalOrBugReportArchiveJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.ProposalOrBugReportJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.library.aws.service.PendingFileService;
import kr.modusplant.shared.library.aws.task.ImagesRemoveTask;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATHS;
import static kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectCommentIdTestUtils.testActivitySubjectCommentId;
import static kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectPostIdTestUtils.testActivitySubjectPostId;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static kr.modusplant.domains.member.common.util.domain.vo.ReportIdTestUtils.testReportId;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_MEMBER_ID;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_PROPOSAL_OR_BUG_REPORT;
import static kr.modusplant.domains.post.common.constant.PostConstant.*;
import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_COMMENT;
import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_POST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class ReportRepositoryAdapterTest implements PostAbuseReportEntityTestUtils, CommentAbuseReportEntityTestUtils,
        ProposalOrBugReportTestUtils, ProposalBugReportEntityTestUtils, ProposalOrBugReportArchiveEntityTestUtils {
    private final PendingFileService pendingFileService = Mockito.mock(PendingFileService.class);
    private final ApplicationEventPublisher applicationEventPublisher = Mockito.mock(ApplicationEventPublisher.class);

    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final ProposalOrBugReportJpaRepository proposalOrBugReportJpaRepository = Mockito.mock(ProposalOrBugReportJpaRepository.class);
    private final ProposalOrBugReportArchiveJpaRepository proposalOrBugReportArchiveJpaRepository = Mockito.mock(ProposalOrBugReportArchiveJpaRepository.class);
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final PostAbuseReportJpaRepository postAbuseReportJpaRepository = Mockito.mock(PostAbuseReportJpaRepository.class);
    private final CommentJpaRepository commentJpaRepository = Mockito.mock(CommentJpaRepository.class);
    private final CommentAbuseReportJpaRepository commentAbuseReportJpaRepository = Mockito.mock(CommentAbuseReportJpaRepository.class);
    private final ProposalOrBugReportArchiveJpaMapper proposalOrBugReportArchiveJpaMapper = Mockito.mock(ProposalOrBugReportArchiveJpaMapper.class);

    private final ReportRepositoryAdapter reportRepositoryAdapter = new ReportRepositoryAdapter(
            pendingFileService, applicationEventPublisher, memberJpaRepository, proposalOrBugReportJpaRepository, proposalOrBugReportArchiveJpaRepository, postJpaRepository, postAbuseReportJpaRepository, commentJpaRepository, commentAbuseReportJpaRepository, proposalOrBugReportArchiveJpaMapper);

    @Test
    @DisplayName("보고서 식별자가 존재할 때 isIdExist로 보고서 존재 여부 반환")
    void testIsIdExist_givenExistedReportId_willReturnResponseInProposalOrBugReport() {
        // given
        given(proposalOrBugReportJpaRepository.existsByUlid(any())).willReturn(true);

        // when
        boolean isReportIdExist = reportRepositoryAdapter.isIdExistInProposalOrBugReport(testReportId);

        // then
        assertThat(isReportIdExist).isTrue();
    }

    @Test
    @DisplayName("보고서 식별자가 존재하지 않을 때 isIdExist로 보고서 존재 여부 반환")
    void testIsIdExist_givenNotFoundReportId_willReturnResponseInProposalOrBugReport() {
        // given
        given(proposalOrBugReportJpaRepository.existsByUlid(any())).willReturn(false);

        // when
        boolean isReportIdExist = reportRepositoryAdapter.isIdExistInProposalOrBugReport(testReportId);

        // then
        assertThat(isReportIdExist).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 보고서로 인해 isUncheckedInProposalOrBugReport 실행 실패")
    void testIsUncheckedInProposalOrBugReport_givenNotFoundReport_willThrowException() {
        // given
        given(proposalOrBugReportJpaRepository.findByUlid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportRepositoryAdapter.isUncheckedInProposalOrBugReport(testReportId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_PROPOSAL_OR_BUG_REPORT);
    }

    @Test
    @DisplayName("존재하지 않는 보고서로 인해 isCheckedInProposalOrBugReport 실행 실패")
    void testIsCheckedInProposalOrBugReport_givenNotFoundReport_willThrowException() {
        // given
        given(proposalOrBugReportJpaRepository.findByUlid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportRepositoryAdapter.isCheckedInProposalOrBugReport(testReportId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_PROPOSAL_OR_BUG_REPORT);
    }

    @Test
    @DisplayName("신고가 존재할 때 isMemberAbusePost로 게시글 신고 여부 반환")
    void testIsMemberAbusePost_givenExistedAbuse_willReturnResponse() {
        // given
        given(postJpaRepository.findByUlid(any())).willReturn(Optional.of(createPublishedPostEntityBuilder().build()));
        given(postAbuseReportJpaRepository.findByMemberIdAndPost(any(), any())).willReturn(Optional.of(createPostAbuseReportEntityBuilder().build()));

        // when
        boolean isMemberAbusePost = reportRepositoryAdapter.isMemberAbusePost(testMemberId, testActivitySubjectPostId);

        // then
        assertThat(isMemberAbusePost).isTrue();
    }

    @Test
    @DisplayName("신고가 존재하지 않을 때 isMemberAbusePost로 게시글 신고 여부 반환")
    void testIsMemberAbusePost_givenNotFoundAbuse_willReturnResponse() {
        // given
        given(postJpaRepository.findByUlid(any())).willReturn(Optional.of(createPublishedPostEntityBuilder().build()));
        given(postAbuseReportJpaRepository.findByMemberIdAndPost(any(), any())).willReturn(Optional.empty());

        // when
        boolean isMemberAbusePost = reportRepositoryAdapter.isMemberAbusePost(testMemberId, testActivitySubjectPostId);

        // then
        assertThat(isMemberAbusePost).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 isMemberAbusePost 실행 실패")
    void testIsMemberAbusePost_givenNotFoundPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportRepositoryAdapter.isMemberAbusePost(testMemberId, testActivitySubjectPostId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);
    }

    @Test
    @DisplayName("신고가 존재할 때 isMemberAbuseComment로 댓글 신고 여부 반환")
    void testIsMemberAbuseComment_givenExistedAbuse_willReturnResponse() {
        // given
        given(commentJpaRepository.findByPostUlidAndPath(any(), any()))
                .willReturn(Optional.of(createCommentEntityBuilder().build()));
        given(commentAbuseReportJpaRepository.findByMemberIdAndComment(any(), any()))
                .willReturn(Optional.of(createCommentAbuseReportEntityBuilder().build()));

        // when
        boolean isMemberAbusePost = reportRepositoryAdapter.isMemberAbuseComment(testMemberId, testActivitySubjectCommentId);

        // then
        assertThat(isMemberAbusePost).isTrue();
    }

    @Test
    @DisplayName("신고가 존재하지 않을 때 isMemberAbuseComment로 댓글 신고 여부 반환")
    void testIsMemberAbuseComment_givenNotFoundAbuse_willReturnResponse() {
        // given
        given(commentJpaRepository.findByPostUlidAndPath(any(), any()))
                .willReturn(Optional.of(createCommentEntityBuilder().build()));
        given(postAbuseReportJpaRepository.findByMemberIdAndPost(any(), any())).willReturn(Optional.empty());

        // when
        boolean isMemberAbusePost = reportRepositoryAdapter.isMemberAbuseComment(testMemberId, testActivitySubjectCommentId);

        // then
        assertThat(isMemberAbusePost).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 댓글로 인해 isMemberAbuseComment 실행 실패")
    void testIsMemberAbuseComment_givenNotFoundComment_willThrowException() {
        // given
        given(commentJpaRepository.findByPostUlidAndPath(any(), any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportRepositoryAdapter.isMemberAbuseComment(testMemberId, testActivitySubjectCommentId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_COMMENT);
    }

    @Test
    @DisplayName("reportProposalOrBug 실행 시 건의 및 버그 제보 저장 성공 및 대기 파일 추적 해제")
    void testReportProposalOrBug_givenValidData_willSaveReportAndUntrackPendingFiles() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntity();
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));

        // when
        reportRepositoryAdapter.reportProposalOrBug(testMemberId, testProposalOrBugReport);

        // then
        verify(proposalOrBugReportJpaRepository, times(1)).save(any(ProposalOrBugReportEntity.class));
        verify(pendingFileService, times(1)).untrackPendingFiles(any());
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 reportProposalOrBug 실행 실패")
    void testReportProposalOrBug_givenNotFoundMember_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> reportRepositoryAdapter.reportProposalOrBug(testMemberId, testProposalOrBugReport));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);

        // then
        verify(proposalOrBugReportJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("존재하는 회원 및 게시글에 대해 reportPostAbuse 실행 시 신고 저장 성공")
    void testReportPostAbuse_givenValidData_willSaveReport() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntity();
        PostEntity mockPostEntity = mock(PostEntity.class);
        PostAbuseReportEntity mockPostAbuseReportEntity = mock(PostAbuseReportEntity.class);
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.of(mockPostEntity));
        given(postAbuseReportJpaRepository.save(any())).willReturn(mockPostAbuseReportEntity);
        given(mockPostAbuseReportEntity.getCreatedAt()).willReturn(TEST_POST_PUBLISHED_AT);

        // when
        reportRepositoryAdapter.reportPostAbuse(testMemberId, testActivitySubjectPostId);

        // then
        verify(postAbuseReportJpaRepository, times(1)).save(any(PostAbuseReportEntity.class));
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 reportPostAbuse 실행 실패")
    void testReportPostAbuse_givenNotFoundMember_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> reportRepositoryAdapter.reportPostAbuse(testMemberId, testActivitySubjectPostId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);

        // then
        verify(postAbuseReportJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 reportPostAbuse 실행 실패")
    void testReportPostAbuse_givenNotFoundPost_willThrowException() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntity();
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> reportRepositoryAdapter.reportPostAbuse(testMemberId, testActivitySubjectPostId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);

        // then
        verify(postAbuseReportJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("존재하는 회원 및 댓글에 대해 reportCommentAbuse 실행 시 신고 저장 성공")
    void testReportCommentAbuse_givenValidData_willSaveReport() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntity();
        CommentEntity commentEntity = mock(CommentEntity.class);
        CommentAbuseReportEntity commentAbuseEntity = mock(CommentAbuseReportEntity.class);

        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(commentJpaRepository.findById(any(CommentCompositeKey.class))).willReturn(Optional.of(commentEntity));
        given(commentAbuseReportJpaRepository.save(any())).willReturn(commentAbuseEntity);
        given(commentAbuseEntity.getCreatedAt()).willReturn(TEST_POST_CREATED_AT);

        // when
        ReportTime reportTime = reportRepositoryAdapter.reportCommentAbuse(testMemberId, testActivitySubjectCommentId);

        // then
        assertThat(reportTime.getValue()).isEqualTo(TEST_POST_CREATED_AT);
        verify(commentAbuseReportJpaRepository, times(1)).save(any(CommentAbuseReportEntity.class));
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 reportCommentAbuse 실행 실패")
    void testReportCommentAbuse_givenNotFoundMember_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> reportRepositoryAdapter.reportCommentAbuse(testMemberId, testActivitySubjectCommentId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);

        // then
        verify(commentAbuseReportJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("존재하지 않는 댓글로 인해 reportCommentAbuse 실행 실패")
    void testReportCommentAbuse_givenNotFoundComment_willThrowException() {
        // given
        MemberEntity memberEntity = createMemberBasicUserEntity();
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(commentJpaRepository.findById(any(CommentCompositeKey.class))).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> reportRepositoryAdapter.reportCommentAbuse(testMemberId, testActivitySubjectCommentId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_COMMENT);

        // then
        verify(commentAbuseReportJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("이미지가 존재하는 보고서의 식별자로 이미지 삭제 작업 발행 및 보고서 보관 활동 수행")
    void testRemoveProposalOrBugReport_givenImagesExist_willPublishImagesRemoveTaskAndArchiveReport() {
        // given
        ProposalOrBugReportEntity reportEntity = createProposalBugReportEntityBuilder().build();
        ProposalOrBugReportArchiveEntity archiveEntity = createProposalOrBugReportArchiveEntity();
        given(proposalOrBugReportJpaRepository.findByUlid(testReportId.getValue())).willReturn(Optional.of(reportEntity));
        given(proposalOrBugReportArchiveJpaMapper.toProposalOrBugReportArchiveEntity(reportEntity)).willReturn(archiveEntity);

        // when
        reportRepositoryAdapter.removeProposalOrBugReport(testReportId);

        // then
        ArgumentCaptor<ImagesRemoveTask> captor = ArgumentCaptor.forClass(ImagesRemoveTask.class);
        verify(applicationEventPublisher, times(1)).publishEvent(captor.capture());
        assertThat(captor.getValue().getImageFileKeys())
                .containsExactlyElementsOf(TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATHS);
        verify(proposalOrBugReportArchiveJpaRepository, times(1)).save(archiveEntity);
        verify(proposalOrBugReportJpaRepository, times(1)).deleteByUlid(testReportId.getValue());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("이미지가 없는 보고서의 식별자로 보고서 보관 활동만 수행")
    void testRemoveProposalOrBugReport_givenNoImages_willOnlyArchiveReport(List<FilenameAndSrcEntityRecord> images) {
        // given
        ProposalOrBugReportEntity reportEntity = createProposalBugReportEntityBuilder().image(images).build();
        ProposalOrBugReportArchiveEntity archiveEntity = createProposalOrBugReportArchiveEntity();
        given(proposalOrBugReportJpaRepository.findByUlid(testReportId.getValue())).willReturn(Optional.of(reportEntity));
        given(proposalOrBugReportArchiveJpaMapper.toProposalOrBugReportArchiveEntity(reportEntity)).willReturn(archiveEntity);

        // when
        reportRepositoryAdapter.removeProposalOrBugReport(testReportId);

        // then
        verifyNoInteractions(applicationEventPublisher);
        verify(proposalOrBugReportArchiveJpaRepository, times(1)).save(archiveEntity);
        verify(proposalOrBugReportJpaRepository, times(1)).deleteByUlid(testReportId.getValue());
    }

    @Test
    @DisplayName("존재하지 않는 보고서의 식별자로 보고서 제거 시 예외 반환")
    void testRemoveProposalOrBugReport_givenNotFoundReport_willThrowException() {
        // given
        given(proposalOrBugReportJpaRepository.findByUlid(testReportId.getValue())).willReturn(Optional.empty());

        // when
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> reportRepositoryAdapter.removeProposalOrBugReport(testReportId));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(NOT_FOUND_PROPOSAL_OR_BUG_REPORT);
        verifyNoInteractions(applicationEventPublisher, proposalOrBugReportArchiveJpaRepository);
    }
}
