package kr.modusplant.domains.member.framework.outbound;

import kr.modusplant.domains.member.common.util.domain.aggregate.ProposalOrBugReportTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.*;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectPostId;
import kr.modusplant.domains.member.domain.vo.ReportPageSize;
import kr.modusplant.domains.member.framework.outbound.jooq.repository.CommentAbuseReportDashboardJooqRepository;
import kr.modusplant.domains.member.framework.outbound.jooq.repository.PostAbuseReportDashboardJooqRepository;
import kr.modusplant.domains.member.framework.outbound.jooq.repository.ProposalOrBugReportDashboardJooqRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.compositekey.CommentAbuseReportDashboardCompositeKey;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.CommentAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.PostAbuseReportDashboardEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.CommentAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.PostAbuseReportDashboardJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.ProposalOrBugReportJpaRepository;
import kr.modusplant.domains.member.usecase.model.read.PostAbuseReportDashboardReadModel;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoAbuseReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoAbuseReportEntity;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.CommentAutoAbuseReportJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.PostAutoAbuseReportJpaRepository;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.ReportConstant.*;
import static kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectCommentIdTestUtils.testActivitySubjectCommentId;
import static kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectPostIdTestUtils.testActivitySubjectPostId;
import static kr.modusplant.domains.member.common.util.domain.vo.ReportIdTestUtils.testReportId;
import static kr.modusplant.domains.member.common.util.domain.vo.ReportTimeTestUtils.testReportTime;
import static kr.modusplant.domains.member.common.util.usecase.model.read.PostAbuseReportDashboardReadModelTestUtils.testPostAbuseReportDashboardReadModelList;
import static kr.modusplant.domains.member.common.util.usecase.model.read.ProposalOrBugReportDashboardReadModelTestUtils.testProposalOrBugReportDashboardCheckedReadModel;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_COMMENT_ABUSE_REPORT;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_POST_ABUSE_REPORT;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_POST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class ReportDashboardRepositoryAdapterTest implements PostAbuseReportEntityTestUtils, CommentAbuseReportEntityTestUtils,
        ProposalOrBugReportTestUtils, ProposalBugReportEntityTestUtils, PostAbuseReportDashboardEntityTestUtils,
        CommentAbuseReportDashboardEntityTestUtils {
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final ProposalOrBugReportJpaRepository proposalOrBugReportJpaRepository = Mockito.mock(ProposalOrBugReportJpaRepository.class);
    private final PostAbuseReportDashboardJpaRepository postAbuseReportDashboardJpaRepository = Mockito.mock(PostAbuseReportDashboardJpaRepository.class);
    private final CommentAbuseReportDashboardJpaRepository commentAbuseReportDashboardJpaRepository = Mockito.mock(CommentAbuseReportDashboardJpaRepository.class);
    private final PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository = Mockito.mock(PostAutoAbuseReportJpaRepository.class);
    private final CommentAutoAbuseReportJpaRepository commentAutoAbuseReportJpaRepository = Mockito.mock(CommentAutoAbuseReportJpaRepository.class);

    private final ProposalOrBugReportDashboardJooqRepository proposalOrBugReportDashboardJooqRepository = Mockito.mock(ProposalOrBugReportDashboardJooqRepository.class);
    private final PostAbuseReportDashboardJooqRepository postAbuseReportDashboardJooqRepository = Mockito.mock(PostAbuseReportDashboardJooqRepository.class);
    private final CommentAbuseReportDashboardJooqRepository commentAbuseReportDashboardJooqRepository = Mockito.mock(CommentAbuseReportDashboardJooqRepository.class);

    private final ReportDashboardRepositoryAdapter reportDashboardRepositoryAdapter = new ReportDashboardRepositoryAdapter(
            postJpaRepository, proposalOrBugReportJpaRepository, postAbuseReportDashboardJpaRepository, commentAbuseReportDashboardJpaRepository,
            postAutoAbuseReportJpaRepository, commentAutoAbuseReportJpaRepository,
            proposalOrBugReportDashboardJooqRepository, postAbuseReportDashboardJooqRepository, commentAbuseReportDashboardJooqRepository);

    @Test
    @DisplayName("유효한 파라미터로 getPostAbuseReports 호출 시 readModel 목록 반환")
    void testGetPostAbuseReports_givenValidParams_willReturnReadModelList() {
        // given
        given(postAbuseReportDashboardJooqRepository.getReadModelsByPageSizeAndStatusAndPostUlid(
                any(), any(), any())).willReturn(testPostAbuseReportDashboardReadModelList);

        // when
        List<PostAbuseReportDashboardReadModel> readModels = reportDashboardRepositoryAdapter.getPostAbuseReports(
                ReportPageSize.create(TEST_REPORT_SIZE), AbuseReportStatus.UNCHECKED, testActivitySubjectPostId);

        // then
        verify(postAbuseReportDashboardJooqRepository, times(1)).getReadModelsByPageSizeAndStatusAndPostUlid(any(), any(), any());
        assertThat(readModels).isEqualTo(testPostAbuseReportDashboardReadModelList);
    }

    @Test
    @DisplayName("checkProposalOrBugReport 실행 시 확인 수행")
    void testCheckProposalOrBugReport_givenValidReportId_willCheckProposalOrBugReport() {
        // given
        given(proposalOrBugReportJpaRepository.findByUlid(any())).willReturn(Optional.of(createProposalBugReportEntityBuilder().member(createMemberBasicUserEntity()).build()));
        given(proposalOrBugReportJpaRepository.save(any())).willReturn(createProposalBugReportEntityBuilder().build());
        given(proposalOrBugReportDashboardJooqRepository.getReadModelByReportId(any())).willReturn(testProposalOrBugReportDashboardCheckedReadModel);

        // when
        reportDashboardRepositoryAdapter.checkProposalOrBugReport(testReportId);

        // then
        verify(proposalOrBugReportDashboardJooqRepository, times(1)).getReadModelByReportId(any());
    }

    @Test
    @DisplayName("DISMISSED 상태의 엔티티가 존재할 때 isDismissedInPostAbuseReportDashboard로 true 반환")
    void testIsDismissedInPostAbuseReportDashboard_givenDismissedEntity_willReturnTrue() {
        // given
        PostAbuseReportDashboardEntity dismissedEntity = createPostAbuseReportDashboardDismissedEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(dismissedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isDismissedInPostAbuseReportDashboard(ActivitySubjectPostId.create(TEST_POST_ULID));

        // then
        verify(postAbuseReportDashboardJpaRepository, times(1)).findById(TEST_POST_ULID);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("UNCHECKED 상태의 엔티티가 존재할 때 isDismissedInPostAbuseReportDashboard로 false 반환")
    void testIsDismissedInPostAbuseReportDashboard_givenUncheckedEntity_willReturnFalse() {
        // given
        PostAbuseReportDashboardEntity uncheckedEntity = createPostAbuseReportDashboardUncheckedEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(uncheckedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isDismissedInPostAbuseReportDashboard(ActivitySubjectPostId.create(TEST_POST_ULID));

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("엔티티가 존재하지 않을 때 isDismissedInPostAbuseReportDashboard로 예외 반환")
    void testIsDismissedInPostAbuseReportDashboard_givenNotFoundEntity_willThrowException() {
        // given
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportDashboardRepositoryAdapter.isDismissedInPostAbuseReportDashboard(ActivitySubjectPostId.create(TEST_POST_ULID)));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST_ABUSE_REPORT);
    }

    @Test
    @DisplayName("엔티티가 존재할 때 dismissPostAbuseReport로 반려 수행")
    void testDismissPostAbuseReport_givenFoundEntity_willProcessAction() {
        // given
        PostAbuseReportDashboardEntity uncheckedEntity = createPostAbuseReportDashboardUncheckedEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(uncheckedEntity));
        given(postAbuseReportDashboardJpaRepository.saveAndFlush(any())).willReturn(uncheckedEntity);

        // when
        reportDashboardRepositoryAdapter.dismissPostAbuseReport(ActivitySubjectPostId.create(TEST_POST_ULID));

        // then
        verify(postAbuseReportDashboardJpaRepository, times(1)).saveAndFlush(any());
        assertThat(uncheckedEntity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(uncheckedEntity.getStatusChangedAt()).isNotNull();
    }

    @Test
    @DisplayName("엔티티가 존재하지 않을 때 dismissPostAbuseReport로 예외 반환")
    void testDismissPostAbuseReport_givenNotFoundEntity_willThrowException() {
        // given
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportDashboardRepositoryAdapter.dismissPostAbuseReport(ActivitySubjectPostId.create(TEST_POST_ULID)));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST_ABUSE_REPORT);
    }

    @Test
    @DisplayName("엔티티가 존재할 때 approvePostAbuseReport로 승인 수행")
    void testApprovePostAbuseReport_givenFoundEntity_willProcessAction() {
        // given
        PostAbuseReportDashboardEntity uncheckedEntity = createPostAbuseReportDashboardUncheckedEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(uncheckedEntity));
        given(postAbuseReportDashboardJpaRepository.saveAndFlush(any())).willReturn(uncheckedEntity);

        // when
        reportDashboardRepositoryAdapter.approvePostAbuseReport(testActivitySubjectPostId);

        // then
        verify(postAbuseReportDashboardJpaRepository, times(1)).saveAndFlush(any());
        assertThat(uncheckedEntity.getStatus()).isEqualTo(AbuseReportStatus.BLINDED);
        assertThat(uncheckedEntity.getStatusChangedAt()).isNotNull();
    }

    @Test
    @DisplayName("엔티티가 존재하지 않을 때 approvePostAbuseReport로 예외 반환")
    void testApprovePostAbuseReport_givenNotFoundEntity_willThrowException() {
        // given
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportDashboardRepositoryAdapter.approvePostAbuseReport(testActivitySubjectPostId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST_ABUSE_REPORT);
    }

    @Test
    @DisplayName("BLINDED 상태의 엔티티가 존재할 때 isApprovedInPostAbuseReportDashboard로 true 반환")
    void testIsApprovedInPostAbuseReportDashboard_givenBlindedEntity_willReturnTrue() {
        // given
        PostAbuseReportDashboardEntity blindedEntity = createPostAbuseReportDashboardBlindedEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(blindedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isApprovedInPostAbuseReportDashboard(testActivitySubjectPostId);

        // then
        verify(postAbuseReportDashboardJpaRepository, times(1)).findById(TEST_POST_ULID);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("UNCHECKED 상태의 엔티티가 존재할 때 isApprovedInPostAbuseReportDashboard로 false 반환")
    void testIsApprovedInPostAbuseReportDashboard_givenUncheckedEntity_willReturnFalse() {
        // given
        PostAbuseReportDashboardEntity uncheckedEntity = createPostAbuseReportDashboardUncheckedEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(uncheckedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isApprovedInPostAbuseReportDashboard(testActivitySubjectPostId);

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("엔티티가 존재하지 않을 때 isApprovedInPostAbuseReportDashboard로 예외 반환")
    void testIsApprovedInPostAbuseReportDashboard_givenNotFoundEntity_willThrowException() {
        // given
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportDashboardRepositoryAdapter.isApprovedInPostAbuseReportDashboard(testActivitySubjectPostId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST_ABUSE_REPORT);
    }

    @Test
    @DisplayName("자동 신고 전용 행이 존재할 때 reflectPostAbuseReport로 활동 수행")
    void testReflectPostAbuseReport_givenAutoOnlyEntity_willProcessAction() {
        // given
        PostAbuseReportDashboardEntity entity = createPostAbuseReportDashboardAutoOnlyEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.reflectPostAbuseReport(testActivitySubjectPostId, testReportTime);

        // then
        verify(postAbuseReportDashboardJpaRepository, times(1)).save(entity);
        assertThat(entity.getReportCount()).isEqualTo(1);
        assertThat(entity.getFirstReportedAt()).isEqualTo(testReportTime.getValue());
        assertThat(entity.getLastReportedAt()).isEqualTo(testReportTime.getValue());
    }

    @Test
    @DisplayName("신고된 엔티티가 존재할 때 reflectPostAbuseReport로 활동 수행")
    void testReflectPostAbuseReport_givenReportedEntity_willProcessAction() {
        // given
        PostAbuseReportDashboardEntity entity = createPostAbuseReportDashboardDismissedEntityBuilder()
                .reportCount(1).statusChangedAt(TEST_REPORT_DISMISSED_AT).build();
        given(postAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.reflectPostAbuseReport(testActivitySubjectPostId, testReportTime);

        // then
        verify(postAbuseReportDashboardJpaRepository, times(1)).save(entity);
        assertThat(entity.getReportCount()).isEqualTo(2);
        assertThat(entity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(entity.getStatusChangedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
        assertThat(entity.getLastReportedAt()).isEqualTo(testReportTime.getValue());
    }

    @Test
    @DisplayName("자동 신고 전용 행이 존재할 때 reflectCommentAbuseReport로 활동 수행")
    void testReflectCommentAbuseReport_givenAutoOnlyEntity_willProcessAction() {
        // given
        CommentAbuseReportDashboardEntity entity = createCommentAbuseReportDashboardAutoOnlyEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.reflectCommentAbuseReport(testActivitySubjectCommentId, testReportTime);

        // then
        verify(commentAbuseReportDashboardJpaRepository, times(1)).save(entity);
        assertThat(entity.getReportCount()).isEqualTo(1);
        assertThat(entity.getFirstReportedAt()).isEqualTo(testReportTime.getValue());
        assertThat(entity.getLastReportedAt()).isEqualTo(testReportTime.getValue());
    }

    @Test
    @DisplayName("신고된 엔티티가 존재할 때 reflectCommentAbuseReport로 활동 수행")
    void testReflectCommentAbuseReport_givenReportedEntity_willProcessAction() {
        // given
        CommentAbuseReportDashboardEntity entity = createCommentAbuseReportDashboardDismissedEntityBuilder()
                .reportCount(1).statusChangedAt(TEST_REPORT_DISMISSED_AT).build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.reflectCommentAbuseReport(testActivitySubjectCommentId, testReportTime);

        // then
        verify(commentAbuseReportDashboardJpaRepository, times(1)).save(entity);
        assertThat(entity.getReportCount()).isEqualTo(2);
        assertThat(entity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(entity.getStatusChangedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
        assertThat(entity.getLastReportedAt()).isEqualTo(testReportTime.getValue());
    }

    @Test
    @DisplayName("대시보드 행이 없을 때 markPostAsAutoDetected로 활동 수행")
    void testMarkPostAsAutoDetected_givenNoDashboard_willProcessAction() {
        // given
        given(postAutoAbuseReportJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(
                PostAutoAbuseReportEntity.builder().postUlid(TEST_POST_ULID).analyzedAt(TEST_REPORT_LATER_ANALYZED_AT).build()));
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());
        PostEntity postEntity = Mockito.mock(PostEntity.class);
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.of(postEntity));

        // when
        reportDashboardRepositoryAdapter.markPostAsAutoDetected(testActivitySubjectPostId);

        // then
        ArgumentCaptor<PostAbuseReportDashboardEntity> entityCaptor = ArgumentCaptor.forClass(PostAbuseReportDashboardEntity.class);
        verify(postAbuseReportDashboardJpaRepository).save(entityCaptor.capture());
        PostAbuseReportDashboardEntity entity = entityCaptor.getValue();
        assertThat(entity.getPost()).isSameAs(postEntity);
        assertThat(entity.getReportCount()).isZero();
        assertThat(entity.getFirstReportedAt()).isNull();
        assertThat(entity.getLastReportedAt()).isNull();
        assertThat(entity.getIsAutoDetected()).isTrue();
        assertThat(entity.getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
    }

    @Test
    @DisplayName("신고된 대시보드 행이 있을 때 markPostAsAutoDetected로 활동 수행")
    void testMarkPostAsAutoDetected_givenReportedDashboard_willProcessAction() {
        // given
        given(postAutoAbuseReportJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(
                PostAutoAbuseReportEntity.builder().postUlid(TEST_POST_ULID).analyzedAt(TEST_REPORT_LATER_ANALYZED_AT).build()));
        PostAbuseReportDashboardEntity entity = createPostAbuseReportDashboardDismissedEntityBuilder()
                .reportCount(1).statusChangedAt(TEST_REPORT_DISMISSED_AT).build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.markPostAsAutoDetected(testActivitySubjectPostId);

        // then
        verify(postAbuseReportDashboardJpaRepository).save(entity);
        assertThat(entity.getReportCount()).isEqualTo(1);
        assertThat(entity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(entity.getStatusChangedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
        assertThat(entity.getLastReportedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getIsAutoDetected()).isTrue();
        assertThat(entity.getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
    }

    @Test
    @DisplayName("저장된 자동 신고가 없을 때 markPostAsAutoDetected로 활동 미수행")
    void testMarkPostAsAutoDetected_givenNoAutoAbuseReport_willNotProcessAction() {
        // given
        given(postAutoAbuseReportJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        reportDashboardRepositoryAdapter.markPostAsAutoDetected(testActivitySubjectPostId);

        // then
        verifyNoInteractions(postAbuseReportDashboardJpaRepository);
    }

    @Test
    @DisplayName("게시글이 없을 때 markPostAsAutoDetected 호출 시 예외 반환")
    void testMarkPostAsAutoDetected_givenNotFoundPost_willThrowException() {
        // given
        given(postAutoAbuseReportJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(
                PostAutoAbuseReportEntity.builder().postUlid(TEST_POST_ULID).analyzedAt(TEST_REPORT_LATER_ANALYZED_AT).build()));
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () ->
                reportDashboardRepositoryAdapter.markPostAsAutoDetected(testActivitySubjectPostId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);
        verify(postAbuseReportDashboardJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("자동 신고 전용 행이 있을 때 unmarkPostAsAutoDetected로 활동 수행")
    void testUnmarkPostAsAutoDetected_givenAutoOnlyRow_willProcessAction() {
        // given
        given(postAutoAbuseReportJpaRepository.existsById(TEST_POST_ULID)).willReturn(false);
        PostAbuseReportDashboardEntity entity = createPostAbuseReportDashboardAutoOnlyEntityBuilder().build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.unmarkPostAsAutoDetected(testActivitySubjectPostId);

        // then
        verify(postAbuseReportDashboardJpaRepository).delete(entity);
        verify(postAbuseReportDashboardJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("신고된 대시보드 행이 있을 때 unmarkPostAsAutoDetected로 활동 수행")
    void testUnmarkPostAsAutoDetected_givenReportedDashboard_willProcessAction() {
        // given
        given(postAutoAbuseReportJpaRepository.existsById(TEST_POST_ULID)).willReturn(false);
        PostAbuseReportDashboardEntity entity = createPostAbuseReportDashboardDismissedEntityBuilder()
                .reportCount(1).statusChangedAt(TEST_REPORT_DISMISSED_AT).isAutoDetected(true).autoDetectedAt(TEST_REPORT_ANALYZED_AT).build();
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.unmarkPostAsAutoDetected(testActivitySubjectPostId);

        // then
        verify(postAbuseReportDashboardJpaRepository).save(entity);
        verify(postAbuseReportDashboardJpaRepository, never()).delete(any());
        assertThat(entity.getReportCount()).isEqualTo(1);
        assertThat(entity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(entity.getStatusChangedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
        assertThat(entity.getLastReportedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getIsAutoDetected()).isFalse();
        assertThat(entity.getAutoDetectedAt()).isNull();
    }

    @Test
    @DisplayName("대시보드 행이 없을 때 unmarkPostAsAutoDetected로 활동 미수행")
    void testUnmarkPostAsAutoDetected_givenNoDashboard_willNotProcessAction() {
        // given
        given(postAutoAbuseReportJpaRepository.existsById(TEST_POST_ULID)).willReturn(false);
        given(postAbuseReportDashboardJpaRepository.findById(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        reportDashboardRepositoryAdapter.unmarkPostAsAutoDetected(testActivitySubjectPostId);

        // then
        verify(postAbuseReportDashboardJpaRepository, never()).save(any());
        verify(postAbuseReportDashboardJpaRepository, never()).delete(any());
    }

    @Test
    @DisplayName("저장된 자동 신고가 있을 때 unmarkPostAsAutoDetected로 활동 미수행")
    void testUnmarkPostAsAutoDetected_givenStoredAutoAbuseReport_willNotProcessAction() {
        // given
        given(postAutoAbuseReportJpaRepository.existsById(TEST_POST_ULID)).willReturn(true);

        // when
        reportDashboardRepositoryAdapter.unmarkPostAsAutoDetected(testActivitySubjectPostId);

        // then
        verifyNoInteractions(postAbuseReportDashboardJpaRepository);
    }

    @Test
    @DisplayName("대시보드 행이 없을 때 markCommentAsAutoDetected로 활동 수행")
    void testMarkCommentAsAutoDetected_givenNoDashboard_willProcessAction() {
        // given
        given(commentAutoAbuseReportJpaRepository.findById(new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.of(
                CommentAutoAbuseReportEntity.builder().postUlid(TEST_POST_ULID).path(TEST_COMMENT_PATH).analyzedAt(TEST_REPORT_LATER_ANALYZED_AT).build()));
        given(commentAbuseReportDashboardJpaRepository.findById(new CommentAbuseReportDashboardCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.empty());

        // when
        reportDashboardRepositoryAdapter.markCommentAsAutoDetected(testActivitySubjectCommentId);

        // then
        ArgumentCaptor<CommentAbuseReportDashboardEntity> entityCaptor = ArgumentCaptor.forClass(CommentAbuseReportDashboardEntity.class);
        verify(commentAbuseReportDashboardJpaRepository).save(entityCaptor.capture());
        CommentAbuseReportDashboardEntity entity = entityCaptor.getValue();
        assertThat(entity.getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(entity.getPath()).isEqualTo(TEST_COMMENT_PATH);
        assertThat(entity.getReportCount()).isZero();
        assertThat(entity.getFirstReportedAt()).isNull();
        assertThat(entity.getLastReportedAt()).isNull();
        assertThat(entity.getIsAutoDetected()).isTrue();
        assertThat(entity.getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
    }

    @Test
    @DisplayName("신고된 대시보드 행이 있을 때 markCommentAsAutoDetected로 활동 수행")
    void testMarkCommentAsAutoDetected_givenReportedDashboard_willProcessAction() {
        // given
        given(commentAutoAbuseReportJpaRepository.findById(new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.of(
                CommentAutoAbuseReportEntity.builder().postUlid(TEST_POST_ULID).path(TEST_COMMENT_PATH).analyzedAt(TEST_REPORT_LATER_ANALYZED_AT).build()));
        CommentAbuseReportDashboardEntity entity = createCommentAbuseReportDashboardDismissedEntityBuilder()
                .reportCount(1).statusChangedAt(TEST_REPORT_DISMISSED_AT).build();
        given(commentAbuseReportDashboardJpaRepository.findById(new CommentAbuseReportDashboardCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.markCommentAsAutoDetected(testActivitySubjectCommentId);

        // then
        verify(commentAbuseReportDashboardJpaRepository).save(entity);
        assertThat(entity.getReportCount()).isEqualTo(1);
        assertThat(entity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(entity.getStatusChangedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
        assertThat(entity.getLastReportedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getIsAutoDetected()).isTrue();
        assertThat(entity.getAutoDetectedAt()).isEqualTo(TEST_REPORT_LATER_ANALYZED_AT);
    }

    @Test
    @DisplayName("저장된 자동 신고가 없을 때 markCommentAsAutoDetected로 활동 미수행")
    void testMarkCommentAsAutoDetected_givenNoAutoAbuseReport_willNotProcessAction() {
        // given
        given(commentAutoAbuseReportJpaRepository.findById(new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.empty());

        // when
        reportDashboardRepositoryAdapter.markCommentAsAutoDetected(testActivitySubjectCommentId);

        // then
        verifyNoInteractions(commentAbuseReportDashboardJpaRepository);
    }

    @Test
    @DisplayName("자동 신고 전용 행이 있을 때 unmarkCommentAsAutoDetected로 활동 수행")
    void testUnmarkCommentAsAutoDetected_givenAutoOnlyRow_willProcessAction() {
        // given
        given(commentAutoAbuseReportJpaRepository.existsById(new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(false);
        CommentAbuseReportDashboardEntity entity = createCommentAbuseReportDashboardAutoOnlyEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(new CommentAbuseReportDashboardCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.unmarkCommentAsAutoDetected(testActivitySubjectCommentId);

        // then
        verify(commentAbuseReportDashboardJpaRepository).delete(entity);
        verify(commentAbuseReportDashboardJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("신고된 대시보드 행이 있을 때 unmarkCommentAsAutoDetected로 활동 수행")
    void testUnmarkCommentAsAutoDetected_givenReportedDashboard_willProcessAction() {
        // given
        given(commentAutoAbuseReportJpaRepository.existsById(new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(false);
        CommentAbuseReportDashboardEntity entity = createCommentAbuseReportDashboardDismissedEntityBuilder()
                .reportCount(1).statusChangedAt(TEST_REPORT_DISMISSED_AT).isAutoDetected(true).autoDetectedAt(TEST_REPORT_ANALYZED_AT).build();
        given(commentAbuseReportDashboardJpaRepository.findById(new CommentAbuseReportDashboardCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.of(entity));

        // when
        reportDashboardRepositoryAdapter.unmarkCommentAsAutoDetected(testActivitySubjectCommentId);

        // then
        verify(commentAbuseReportDashboardJpaRepository).save(entity);
        verify(commentAbuseReportDashboardJpaRepository, never()).delete(any());
        assertThat(entity.getReportCount()).isEqualTo(1);
        assertThat(entity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(entity.getStatusChangedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getFirstReportedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
        assertThat(entity.getLastReportedAt()).isEqualTo(TEST_REPORT_DISMISSED_AT);
        assertThat(entity.getIsAutoDetected()).isFalse();
        assertThat(entity.getAutoDetectedAt()).isNull();
    }

    @Test
    @DisplayName("대시보드 행이 없을 때 unmarkCommentAsAutoDetected로 활동 미수행")
    void testUnmarkCommentAsAutoDetected_givenNoDashboard_willNotProcessAction() {
        // given
        given(commentAutoAbuseReportJpaRepository.existsById(new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(false);
        given(commentAbuseReportDashboardJpaRepository.findById(new CommentAbuseReportDashboardCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(Optional.empty());

        // when
        reportDashboardRepositoryAdapter.unmarkCommentAsAutoDetected(testActivitySubjectCommentId);

        // then
        verify(commentAbuseReportDashboardJpaRepository, never()).save(any());
        verify(commentAbuseReportDashboardJpaRepository, never()).delete(any());
    }

    @Test
    @DisplayName("저장된 자동 신고가 있을 때 unmarkCommentAsAutoDetected로 활동 미수행")
    void testUnmarkCommentAsAutoDetected_givenStoredAutoAbuseReport_willNotProcessAction() {
        // given
        given(commentAutoAbuseReportJpaRepository.existsById(new CommentAutoAbuseReportCompositeKey(TEST_POST_ULID, TEST_COMMENT_PATH))).willReturn(true);

        // when
        reportDashboardRepositoryAdapter.unmarkCommentAsAutoDetected(testActivitySubjectCommentId);

        // then
        verifyNoInteractions(commentAbuseReportDashboardJpaRepository);
    }

    @Test
    @DisplayName("엔티티가 존재할 때 dismissCommentAbuseReport로 반려 수행")
    void testDismissCommentAbuseReport_givenFoundEntity_willProcessAction() {
        // given
        CommentAbuseReportDashboardEntity uncheckedEntity = createCommentAbuseReportDashboardUncheckedEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(uncheckedEntity));

        // when
        reportDashboardRepositoryAdapter.dismissCommentAbuseReport(testActivitySubjectCommentId);

        // then
        verify(commentAbuseReportDashboardJpaRepository, times(1)).saveAndFlush(uncheckedEntity);
        assertThat(uncheckedEntity.getStatus()).isEqualTo(AbuseReportStatus.DISMISSED);
        assertThat(uncheckedEntity.getStatusChangedAt()).isNotNull();
    }

    @Test
    @DisplayName("엔티티가 존재할 때 approveCommentAbuseReport로 승인 수행")
    void testApproveCommentAbuseReport_givenFoundEntity_willProcessAction() {
        // given
        CommentAbuseReportDashboardEntity uncheckedEntity = createCommentAbuseReportDashboardUncheckedEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(uncheckedEntity));

        // when
        reportDashboardRepositoryAdapter.approveCommentAbuseReport(testActivitySubjectCommentId);

        // then
        verify(commentAbuseReportDashboardJpaRepository, times(1)).saveAndFlush(uncheckedEntity);
        assertThat(uncheckedEntity.getStatus()).isEqualTo(AbuseReportStatus.BLINDED);
        assertThat(uncheckedEntity.getStatusChangedAt()).isNotNull();
    }

    @Test
    @DisplayName("DISMISSED 상태의 엔티티가 존재할 때 isDismissedInCommentAbuseReportDashboard로 true 반환")
    void testIsDismissedInCommentAbuseReportDashboard_givenDismissedEntity_willReturnTrue() {
        // given
        CommentAbuseReportDashboardEntity dismissedEntity = createCommentAbuseReportDashboardDismissedEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(dismissedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isDismissedInCommentAbuseReportDashboard(testActivitySubjectCommentId);

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("UNCHECKED 상태의 엔티티가 존재할 때 isDismissedInCommentAbuseReportDashboard로 false 반환")
    void testIsDismissedInCommentAbuseReportDashboard_givenUncheckedEntity_willReturnFalse() {
        // given
        CommentAbuseReportDashboardEntity uncheckedEntity = createCommentAbuseReportDashboardUncheckedEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(uncheckedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isDismissedInCommentAbuseReportDashboard(testActivitySubjectCommentId);

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("엔티티가 존재하지 않을 때 isDismissedInCommentAbuseReportDashboard로 예외 반환")
    void testIsDismissedInCommentAbuseReportDashboard_givenNotFoundEntity_willThrowException() {
        // given
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportDashboardRepositoryAdapter.isDismissedInCommentAbuseReportDashboard(testActivitySubjectCommentId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_COMMENT_ABUSE_REPORT);
    }

    @Test
    @DisplayName("BLINDED 상태의 엔티티가 존재할 때 isApprovedInCommentAbuseReportDashboard로 true 반환")
    void testIsApprovedInCommentAbuseReportDashboard_givenBlindedEntity_willReturnTrue() {
        // given
        CommentAbuseReportDashboardEntity blindedEntity = createCommentAbuseReportDashboardBlindedEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(blindedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isApprovedInCommentAbuseReportDashboard(testActivitySubjectCommentId);

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("UNCHECKED 상태의 엔티티가 존재할 때 isApprovedInCommentAbuseReportDashboard로 false 반환")
    void testIsApprovedInCommentAbuseReportDashboard_givenUncheckedEntity_willReturnFalse() {
        // given
        CommentAbuseReportDashboardEntity uncheckedEntity = createCommentAbuseReportDashboardUncheckedEntityBuilder().build();
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.of(uncheckedEntity));

        // when
        boolean result = reportDashboardRepositoryAdapter.isApprovedInCommentAbuseReportDashboard(testActivitySubjectCommentId);

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("엔티티가 존재하지 않을 때 isApprovedInCommentAbuseReportDashboard로 예외 반환")
    void testIsApprovedInCommentAbuseReportDashboard_givenNotFoundEntity_willThrowException() {
        // given
        given(commentAbuseReportDashboardJpaRepository.findById(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class,
                () -> reportDashboardRepositoryAdapter.isApprovedInCommentAbuseReportDashboard(testActivitySubjectCommentId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_COMMENT_ABUSE_REPORT);
    }
}
