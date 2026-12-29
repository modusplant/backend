package kr.modusplant.domains.member.adapter.controller;

import kr.modusplant.domains.account.social.domain.exception.SocialAccountConflictException;
import kr.modusplant.domains.account.social.domain.exception.SocialActionRequiredException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.domain.task.SocialAccessRevokeTask;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.comment.common.util.framework.outbound.jpa.entity.CommentEntityTestUtils;
import kr.modusplant.domains.member.adapter.helper.MemberImageIOHelper;
import kr.modusplant.domains.member.adapter.helper.MemberValidationHelper;
import kr.modusplant.domains.member.adapter.mapper.MemberProfileMapperImpl;
import kr.modusplant.domains.member.adapter.translator.MemberSocialTranslator;
import kr.modusplant.domains.member.common.util.domain.aggregate.MemberProfileTestUtils;
import kr.modusplant.domains.member.common.util.domain.aggregate.MemberTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.CommentAbuseReportEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberProfileEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.PostAbuseReportEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.ProposalBugReportEntityTestUtils;
import kr.modusplant.domains.member.domain.aggregate.Member;
import kr.modusplant.domains.member.domain.aggregate.MemberProfile;
import kr.modusplant.domains.member.domain.entity.MemberProfileImage;
import kr.modusplant.domains.member.domain.event.*;
import kr.modusplant.domains.member.domain.vo.MemberId;
import kr.modusplant.domains.member.domain.vo.MemberProfileImagePath;
import kr.modusplant.domains.member.domain.vo.ReportImagePath;
import kr.modusplant.domains.member.domain.vo.nullobject.EmptyMemberProfileIntroduction;
import kr.modusplant.domains.member.framework.outbound.MemberRepositoryAdapter;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.ActivitySubjectCommentRepositoryJpaAdapter;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.ActivitySubjectPostRepositoryJpaAdapter;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberProfileRepositoryJpaAdapter;
import kr.modusplant.domains.member.usecase.port.mapper.MemberProfileMapper;
import kr.modusplant.domains.member.usecase.port.mapper.ProposalOrBugReportMapper;
import kr.modusplant.domains.member.usecase.port.repository.*;
import kr.modusplant.domains.member.usecase.record.*;
import kr.modusplant.domains.member.usecase.response.MemberProfilePrepareResponse;
import kr.modusplant.domains.member.usecase.response.MemberProfileResponseWithImagePath;
import kr.modusplant.domains.member.usecase.response.MemberProfileResponseWithImageUrl;
import kr.modusplant.domains.member.usecase.response.ProposalOrBugReportPrepareResponse;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.infrastructure.jwt.task.AccessTokenBlacklistTask;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.ExistsValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.NotAccessibleException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import kr.modusplant.shared.generator.UlidGeneratorHolder;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import kr.modusplant.shared.kernel.validator.NicknameValidator;
import kr.modusplant.shared.library.aws.exception.NotFoundFileKeyOnS3Exception;
import kr.modusplant.shared.library.aws.exception.enums.AWSErrorCode;
import kr.modusplant.shared.library.aws.service.AmazonS3Service;
import kr.modusplant.shared.library.jpa.exception.ExistsEntityException;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.generator.UlidIdGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.springframework.context.ApplicationEventPublisher;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN;
import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_CODE;
import static kr.modusplant.domains.account.social.common.constant.SocialStringConstant.TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN;
import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_NICKNAME;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.*;
import static kr.modusplant.domains.member.common.constant.MemberWithdrawConstant.MEMBER_WITHDRAW_BASIC_USER_OPINION;
import static kr.modusplant.domains.member.common.constant.MemberWithdrawConstant.MEMBER_WITHDRAW_BASIC_USER_REASON;
import static kr.modusplant.domains.member.common.constant.ReportConstant.*;
import static kr.modusplant.domains.member.common.util.domain.entity.MemberProfileImageTestUtils.testMemberProfileImageWithEmptyPathAndBytes;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberStatusTestUtils.testMemberActiveStatus;
import static kr.modusplant.domains.member.common.util.domain.vo.ReportTimeTestUtils.testReportTime;
import static kr.modusplant.domains.member.common.util.usecase.record.CommentAbuseReportRecordTestUtils.testCommentAbuseReportRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberCancelPostBookmarkRecordTestUtils.testMemberPostBookmarkCancelRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberCommentChooseRecordTestUtils.testMemberCommentChooseRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberCommentLikeRecordTestUtils.testMemberCommentLikeRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberCommentUnlikeRecordTestUtils.testMemberCommentUnlikeRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberNicknameCheckRecordTestUtils.testMemberNicknameCheckRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberPostBookmarkRecordTestUtils.testMemberPostBookmarkRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberPostLikeRecordTestUtils.testMemberPostLikeRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberPostUnlikeRecordTestUtils.testMemberPostUnlikeRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberProfileGetRecordTestUtils.testMemberProfileGetRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberProfileImagePrepareRecord_V2TestUtils.testMemberProfileImagePrepareRecordV2;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberProfileOverrideRecordTestUtils.testMemberProfileOverrideRecordV3;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberProfileOverrideRecordTestUtils.testMemberProfileOverrideRecordV4;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberRoleGetRecordTestUtils.testMemberRoleGetRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberWithdrawalRecordTestUtils.testBasicMemberWithdrawalRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.MemberWithdrawalRecordTestUtils.testKakaoMemberWithdrawalRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.PostAbuseReportRecordTestUtils.testPostAbuseReportRecord;
import static kr.modusplant.domains.member.common.util.usecase.record.ProposalOrBugReportImagePrepareRecord_V2TestUtils.testProposalOrBugReportImagePrepareRecord_V2;
import static kr.modusplant.domains.member.common.util.usecase.record.ProposalOrBugReportRecord_V2TestUtils.testProposalOrBugReportRecord_v2;
import static kr.modusplant.domains.member.common.util.usecase.response.MemberProfilePrepareResponseTestUtils.testMemberProfilePrepareResponse;
import static kr.modusplant.domains.member.common.util.usecase.response.MemberProfileResponseTestUtils.*;
import static kr.modusplant.domains.member.common.util.usecase.response.MemberRoleResponseTestUtils.testMemberRoleResponse;
import static kr.modusplant.domains.member.common.util.usecase.response.ProposalOrBugReportPrepareResponseTestUtils.testProposalOrBugReportImagePrepareResponse1;
import static kr.modusplant.domains.member.common.util.usecase.response.ProposalOrBugReportPrepareResponseTestUtils.testProposalOrBugReportPrepareResponse;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.*;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.ACCESS;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;
import static kr.modusplant.shared.kernel.common.util.NicknameTestUtils.testNormalUserNickname;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

class MemberControllerTest implements
        MemberTestUtils, MemberProfileTestUtils,
        MemberProfileEntityTestUtils, PostEntityTestUtils, CommentEntityTestUtils,
        ProposalBugReportEntityTestUtils, PostAbuseReportEntityTestUtils, CommentAbuseReportEntityTestUtils {
    @SuppressWarnings("unused")
    private final UlidGeneratorHolder ulidGeneratorHolder = new UlidGeneratorHolder(new UlidIdGenerator());

    private final ApplicationEventPublisher applicationEventPublisher = Mockito.mock(ApplicationEventPublisher.class);

    private final JwtTokenProvider jwtTokenProvider = Mockito.mock(JwtTokenProvider.class);
    private final AmazonS3Service amazonS3Service = Mockito.mock(AmazonS3Service.class);
    private final ProhibitedWordHolder prohibitedWordHolder = Mockito.mock(ProhibitedWordHolder.class);
    private final NicknameValidator nicknameValidator = Mockito.mock(NicknameValidator.class);
    private final MemberImageIOHelper memberImageIOHelper = Mockito.mock(MemberImageIOHelper.class);
    private final MemberValidationHelper memberValidationHelper = Mockito.mock(MemberValidationHelper.class);
    private final MemberProfileMapper memberProfileMapper = new MemberProfileMapperImpl(amazonS3Service);
    private final ProposalOrBugReportMapper proposalOrBugReportMapper = Mockito.mock(ProposalOrBugReportMapper.class);
    private final MemberSocialTranslator memberSocialTranslator = Mockito.mock(MemberSocialTranslator.class);

    private final MemberRepository memberRepository = Mockito.mock(MemberRepositoryAdapter.class);
    private final MemberProfileRepository memberProfileRepository = Mockito.mock(MemberProfileRepositoryJpaAdapter.class);
    private final ActivitySubjectPostRepository activitySubjectPostRepository = Mockito.mock(ActivitySubjectPostRepositoryJpaAdapter.class);
    private final ActivitySubjectCommentRepository activitySubjectCommentRepository = Mockito.mock(ActivitySubjectCommentRepositoryJpaAdapter.class);
    private final ActivitySubjectPostCacheRepository activitySubjectPostCacheRepository = Mockito.mock(ActivitySubjectPostCacheRepository.class);
    private final ReportRepository reportRepository = Mockito.mock(ReportRepository.class);

    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);

    private final MemberController memberController = new MemberController(jwtTokenProvider, prohibitedWordHolder, nicknameValidator, memberImageIOHelper, memberValidationHelper, memberProfileMapper, proposalOrBugReportMapper, memberSocialTranslator, memberRepository, memberProfileRepository, activitySubjectPostRepository, activitySubjectCommentRepository, activitySubjectPostCacheRepository, reportRepository, applicationEventPublisher);

    private final NotFoundEntityException notFoundEntityExceptionForMember = new NotFoundEntityException(NOT_FOUND_MEMBER_ID, "memberId");
    private final NotFoundEntityException notFoundEntityExceptionForActivitySubjectPost = new NotFoundEntityException(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID, "activitySubjectPostId");
    private final NotFoundEntityException notFoundEntityExceptionForActivitySubjectComment = new NotFoundEntityException(NOT_FOUND_ACTIVITY_SUBJECT_COMMENT_ID, "activitySubjectCommentId");

    @Nested
    @DisplayName("checkExistedNickname으로 회원 닉네임 중복 확인")
    class CheckExistedNicknameTest {
        @Test
        @DisplayName("닉네임이 존재할 때 참 반환")
        void testCheckExistedNickname_givenExistedNickname_willReturnTrue() {
            // given
            given(memberRepository.isNicknameExist(any())).willReturn(true);

            // when & then
            assertThat(memberController.checkExistedNickname(testMemberNicknameCheckRecord)).isEqualTo(true);
        }

        @Test
        @DisplayName("닉네임이 존재하지 않을 때 거짓 반환")
        void testCheckExistedNickname_givenNotFoundNickname_willReturnFalse() {
            // given
            given(memberRepository.isNicknameExist(any())).willReturn(false);

            // when & then
            assertThat(memberController.checkExistedNickname(testMemberNicknameCheckRecord)).isEqualTo(false);
        }

        @Test
        @DisplayName("금지된 말을 포함한 닉네임으로 예외 반환")
        void testCheckExistedNickname_givenNicknameWithProhibitedWord_willThrowException() {
            // given
            willThrow(new InvalidValueException(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME, "nickname"))
                    .given(nicknameValidator).validate(any());

            // when
            InvalidValueException exception = assertThrows(InvalidValueException.class,
                    () -> memberController.checkExistedNickname(testMemberNicknameCheckRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME);
            verify(memberRepository, never()).isNicknameExist(any());
        }
    }

    @Test
    @DisplayName("기존에 저장된 회원 프로필이 있을 때 getProfile로 회원 프로필 조회")
    void testGetProfile_givenValidGetRecordAndStoredMemberProfile_willReturnResponse() throws IOException {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberProfileRepository.getByIdWithoutImageBytes(any())).willReturn(createMemberProfile());
        given(amazonS3Service.generateGetPresignedUrl(any())).willReturn(MEMBER_PROFILE_BASIC_USER_IMAGE_URL);

        // when & then
        assertThat(memberController.getProfile(testMemberProfileGetRecord)).isEqualTo(testMemberProfileResponseWithImageUrlV1);
    }

    @Test
    @DisplayName("기존에 저장된 회원이 있을 때 getRole로 회원 권한 조회")
    void testGetRole_givenValidGetRecordAndStoredMember_willReturnResponse() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getRole(any())).willReturn(Role.USER);

        // when & then
        assertThat(memberController.getRole(testMemberRoleGetRecord)).isEqualTo(testMemberRoleResponse);
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 getRole로 회원 권한 조회 실패")
    void testGetRole_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.getRole(testMemberRoleGetRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("prepareMemberProfileImage로 이미지 준비 응답 반환")
    void testPrepareMemberProfileImage_givenValidRecord_willReturnResponse() throws IOException {
        // given
        MemberProfile memberProfile = createMemberProfile();
        MemberProfileImage originalMemberProfileImage = memberProfile.getMemberProfileImage();
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberProfileRepository.getByIdWithoutImageBytes(any())).willReturn(memberProfile);
        willDoNothing().given(memberImageIOHelper).deleteImage(any());
        given(memberImageIOHelper.issueStorageUrl(any(MemberProfileImagePath.class), any())).willReturn(MEMBER_PROFILE_BASIC_USER_IMAGE_STORAGE_URL);

        // when
        MemberProfilePrepareResponse memberProfilePrepareResponse =
                memberController.prepareMemberProfileImage(testMemberProfileImagePrepareRecordV2);

        // then
        assertThat(memberProfilePrepareResponse).isEqualTo(testMemberProfilePrepareResponse);
        verify(memberImageIOHelper).deleteImage(originalMemberProfileImage);
        assertThat(memberProfile.getMemberProfileImage()).isEqualTo(testMemberProfileImageWithEmptyPathAndBytes);
        verify(memberProfileRepository, times(1)).update(memberProfile, false);
    }

    @Test
    @DisplayName("기존 이미지가 없는 회원 프로필로 prepareMemberProfileImage로 이미지 준비 응답 반환")
    void testPrepareMemberProfileImage_givenExistingProfileWithoutImage_willReturnResponse() throws IOException {
        // given
        MemberProfile memberProfile = createMemberProfileWithoutImage();
        MemberProfileImage originalMemberProfileImage = memberProfile.getMemberProfileImage();
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberProfileRepository.getByIdWithoutImageBytes(any())).willReturn(memberProfile);
        willDoNothing().given(memberImageIOHelper).deleteImage(any());
        given(memberImageIOHelper.issueStorageUrl(any(MemberProfileImagePath.class), any())).willReturn(MEMBER_PROFILE_BASIC_USER_IMAGE_STORAGE_URL);

        // when
        MemberProfilePrepareResponse memberProfilePrepareResponse =
                memberController.prepareMemberProfileImage(testMemberProfileImagePrepareRecordV2);

        // then
        assertThat(memberProfilePrepareResponse).isEqualTo(testMemberProfilePrepareResponse);
        verify(memberImageIOHelper).deleteImage(originalMemberProfileImage);
        assertThat(memberProfile.getMemberProfileImage()).isEqualTo(testMemberProfileImageWithEmptyPathAndBytes);
        verify(memberProfileRepository, times(1)).update(memberProfile, false);
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 prepareMemberProfileImage로 이미지 준비 실패")
    void testPrepareMemberProfileImage_givenNotFoundMember_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.prepareMemberProfileImage(testMemberProfileImagePrepareRecordV2));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("이미지가 있는 데이터로 prepareProposalOrBugReportImage로 이미지 준비 응답 반환")
    void testPrepareProposalOrBugReportImage_givenExistedImage_willReturnResponse() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberImageIOHelper.issueStorageUrl(any(ReportImagePath.class), any())).willReturn(TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_STORAGE_URL_1);
        given(proposalOrBugReportMapper.toProposalOrBugReportImagePrepareResponse(any(), any())).willReturn(testProposalOrBugReportImagePrepareResponse1);
        given(proposalOrBugReportMapper.toProposalOrBugReportPrepareResponse(any(), anyList())).willReturn(testProposalOrBugReportPrepareResponse);

        // when
        ProposalOrBugReportPrepareResponse response =
                memberController.prepareProposalOrBugReportImage(testProposalOrBugReportImagePrepareRecord_V2);

        // then
        assertThat(response).isEqualTo(testProposalOrBugReportPrepareResponse);
        verify(memberImageIOHelper, times(3)).issueStorageUrl(any(ReportImagePath.class), any());
        verify(proposalOrBugReportMapper, times(3)).toProposalOrBugReportImagePrepareResponse(any(), any());
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 prepareProposalOrBugReportImage로 이미지 준비 실패")
    void testPrepareProposalOrBugReportImage_givenNotFoundMember_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.prepareProposalOrBugReportImage(testProposalOrBugReportImagePrepareRecord_V2));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("filenames가 비어 있어 prepareProposalOrBugReportImage로 이미지 준비 실패")
    void testPrepareProposalOrBugReportImage_givenEmptyFilenames_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());

        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> memberController.prepareProposalOrBugReportImage(
                        new ProposalOrBugReportImagePrepareRecord_V2(MEMBER_BASIC_USER_UUID, List.of(), TEST_REPORT_IMAGE_CONTENT_TYPES)));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_VALUE);
    }

    @Test
    @DisplayName("contentTypes가 비어 있어 prepareProposalOrBugReportImage로 이미지 준비 실패")
    void testPrepareProposalOrBugReportImage_givenEmptyContentTypes_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());

        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> memberController.prepareProposalOrBugReportImage(
                        new ProposalOrBugReportImagePrepareRecord_V2(MEMBER_BASIC_USER_UUID, TEST_REPORT_IMAGE_FILE_NAMES, List.of())));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_VALUE);
    }

    @Test
    @DisplayName("파일명 리스트의 크기와 컨텐츠 타입 리스트의 크기가 달라 prepareProposalOrBugReportImage로 이미지 준비 실패")
    void testPrepareProposalOrBugReportImage_givenMismatchedSize_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class,
                () -> memberController.prepareProposalOrBugReportImage(
                        new ProposalOrBugReportImagePrepareRecord_V2(
                                MEMBER_BASIC_USER_UUID, TEST_REPORT_IMAGE_FILE_NAMES, List.of(TEST_REPORT_IMAGE_CONTENT_TYPE, TEST_REPORT_IMAGE_CONTENT_TYPE))));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(MISMATCHED_REPORT_IMAGE_SIZE);
    }

    @Test
    @DisplayName("최대 개수를 초과하는 파일명 리스트로 인해 prepareProposalOrBugReportImage로 이미지 준비 실패")
    void testPrepareProposalOrBugReportImage_givenSizeOutOfRange_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        List<String> fourFilenames = List.of(TEST_REPORT_IMAGE_FILE_NAME_1_PNG, TEST_REPORT_IMAGE_FILE_NAME_2_PNG, TEST_REPORT_IMAGE_FILE_NAME_3_PNG, TEST_REPORT_IMAGE_FILE_NAME_1_PNG);
        List<String> fourContentTypes = List.of(TEST_REPORT_IMAGE_CONTENT_TYPE, TEST_REPORT_IMAGE_CONTENT_TYPE, TEST_REPORT_IMAGE_CONTENT_TYPE, TEST_REPORT_IMAGE_CONTENT_TYPE);

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class,
                () -> memberController.prepareProposalOrBugReportImage(
                        new ProposalOrBugReportImagePrepareRecord_V2(MEMBER_BASIC_USER_UUID, fourFilenames, fourContentTypes)));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PROPOSAL_OR_BUG_REPORT_IMAGE_NUMBER_OUT_OF_RANGE);
    }

    @Test
    @DisplayName("중복된 파일명을 가진 파일명 리스트로 인해 prepareProposalOrBugReportImage로 이미지 준비 실패")
    void testPrepareProposalOrBugReportImage_givenDuplicateFilenames_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        List<String> duplicateFilenames = List.of(TEST_REPORT_IMAGE_FILE_NAME_1_PNG, TEST_REPORT_IMAGE_FILE_NAME_1_PNG, TEST_REPORT_IMAGE_FILE_NAME_2_PNG);

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class,
                () -> memberController.prepareProposalOrBugReportImage(
                        new ProposalOrBugReportImagePrepareRecord_V2(MEMBER_BASIC_USER_UUID, duplicateFilenames, TEST_REPORT_IMAGE_CONTENT_TYPES)));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(DUPLICATED_REPORT_IMAGE_FILE_NAME);
    }

    @Test
    @DisplayName("대소문자만 다른 파일명을 가진 파일명 리스트로 인해 prepareProposalOrBugReportImage로 이미지 준비 실패")
    void testPrepareProposalOrBugReportImage_givenFilenamesDifferingOnlyInCase_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        List<String> filenames = List.of(TEST_REPORT_IMAGE_FILE_NAME_1_PNG, "image_0.PNG", TEST_REPORT_IMAGE_FILE_NAME_2_PNG);

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class,
                () -> memberController.prepareProposalOrBugReportImage(
                        new ProposalOrBugReportImagePrepareRecord_V2(MEMBER_BASIC_USER_UUID, filenames, TEST_REPORT_IMAGE_CONTENT_TYPES)));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(DUPLICATED_REPORT_IMAGE_FILE_NAME);
    }

    @Test
    @DisplayName("파일 키를 포함해서 존재하는 모든 데이터로 overrideProfile V3로 프로필 덮어쓰기")
    void testOverrideProfileV3_givenExistedData_willReturnResponse() throws IOException {
        // given
        MemberProfile memberProfile = createMemberProfile();
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.empty());
        given(prohibitedWordHolder.maskProhibitedWord(any())).willReturn(MEMBER_PROFILE_BASIC_USER_INTRODUCTION);
        willDoNothing().given(memberImageIOHelper).validateIfImageExistsInStorage(any());
        given(memberProfileRepository.getByIdWithoutImageBytes(any())).willReturn(memberProfile);
        willDoNothing().given(memberImageIOHelper).deleteImage(any());
        given(memberProfileRepository.update(any(), eq(true))).willReturn(memberProfile);

        // when
        MemberProfileResponseWithImagePath memberProfileResponseWithImagePath = memberController.overrideProfile(testMemberProfileOverrideRecordV3);

        // then
        assertThat(memberProfileResponseWithImagePath).isEqualTo(testMemberProfileResponseWithImagePathV3);
        verify(memberImageIOHelper, times(1)).deleteImage(memberProfile.getMemberProfileImage());
        verify(memberProfileRepository, times(1)).update(any(), eq(true));
    }

    @Test
    @DisplayName("파일 키가 없는 데이터로 overrideProfile V3로 프로필 덮어쓰기")
    void testOverrideProfileV3_givenNullFileKey_willReturnResponse() throws IOException {
        // given
        MemberProfile memberProfile = MemberProfile.create(testMemberId, testMemberProfileImageWithEmptyPathAndBytes, EmptyMemberProfileIntroduction.create(), testNormalUserNickname);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.empty());
        willDoNothing().given(memberImageIOHelper).validateIfImageExistsInStorage(any());
        given(memberProfileRepository.getByIdWithoutImageBytes(any())).willReturn(memberProfile);
        willDoNothing().given(memberImageIOHelper).deleteImage(any());
        given(memberProfileRepository.update(any(), eq(true))).willReturn(memberProfile);

        // when
        MemberProfileResponseWithImagePath memberProfileResponseWithImagePath = memberController.overrideProfile(
                new MemberProfileOverrideRecord_V3(MEMBER_BASIC_USER_UUID, null, null, MEMBER_BASIC_USER_NICKNAME));

        // then
        assertThat(memberProfileResponseWithImagePath.id()).isEqualTo(MEMBER_BASIC_USER_UUID);
        assertThat(memberProfileResponseWithImagePath.imagePath()).isEqualTo(null);
        assertThat(memberProfileResponseWithImagePath.introduction()).isEqualTo(null);
        assertThat(memberProfileResponseWithImagePath.nickname()).isEqualTo(MEMBER_BASIC_USER_NICKNAME);
        verify(memberImageIOHelper, times(1)).deleteImage(memberProfile.getMemberProfileImage());
        verify(memberProfileRepository, times(1)).update(any(), eq(true));
    }

    @Test
    @DisplayName("존재하지 않는 아이디로 인해 overrideProfile V3로 프로필 덮어쓰기 실패")
    void testValidateMemberIdAndNicknameBeforeOverrideProfileV3_givenNotFoundId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when & then
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV3));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("닉네임에 사용된 금지된 말로 인해 overrideProfile V3로 프로필 덮어쓰기 실패")
    void testValidateThatHasProhibitedWordV3_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(new InvalidValueException(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME, "nickname"))
                .given(nicknameValidator).validate(any());

        // when & then
        InvalidValueException invalidValueException = assertThrows(
                InvalidValueException.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV3));
        assertThat(invalidValueException.getErrorCode()).isEqualTo(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME);
    }

    @Test
    @DisplayName("이미 존재하는 닉네임으로 인해 overrideProfile V3로 프로필 덮어쓰기 실패")
    void testValidateV3_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.of(Member.create(MemberId.generate(), testMemberActiveStatus, testNormalUserNickname)));

        // when & then
        ExistsEntityException existsEntityException = assertThrows(
                ExistsEntityException.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV3));
        assertThat(existsEntityException.getErrorCode()).isEqualTo(KernelErrorCode.EXISTS_NICKNAME);
    }

    @Test
    @DisplayName("존재하지 않는 이미지 경로로 인해 overrideProfile V3로 프로필 덮어쓰기 실패")
    void testValidateThatImagePathNotExistsV3_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.empty());
        willThrow(new NotFoundFileKeyOnS3Exception()).given(memberImageIOHelper).validateIfImageExistsInStorage(any());

        // when & then
        NotFoundFileKeyOnS3Exception notFoundFileKeyOnS3Exception = assertThrows(
                NotFoundFileKeyOnS3Exception.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV3));
        assertThat(notFoundFileKeyOnS3Exception.getErrorCode()).isEqualTo(AWSErrorCode.NOT_FOUND_FILE_KEY_ON_S3);
    }

    @Test
    @DisplayName("파일 키를 포함해서 존재하는 모든 데이터로 overrideProfile V4로 프로필 덮어쓰기")
    void testOverrideProfileV4_givenExistedData_willReturnResponse() throws IOException {
        // given
        MemberProfile memberProfile = createMemberProfile();
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.empty());
        given(prohibitedWordHolder.maskProhibitedWord(any())).willReturn(MEMBER_PROFILE_BASIC_USER_INTRODUCTION);
        willDoNothing().given(memberImageIOHelper).validateIfImageExistsInStorage(any());
        given(memberProfileRepository.getByIdWithoutImageBytes(any())).willReturn(memberProfile);
        willDoNothing().given(memberImageIOHelper).deleteImage(any());
        given(memberProfileRepository.update(any(), eq(true))).willReturn(memberProfile);
        given(amazonS3Service.generateGetPresignedUrl(any())).willReturn(MEMBER_PROFILE_BASIC_USER_IMAGE_URL);

        // when
        MemberProfileResponseWithImageUrl memberProfileResponseWithImageUrl = memberController.overrideProfile(testMemberProfileOverrideRecordV4);

        // then
        assertThat(memberProfileResponseWithImageUrl).isEqualTo(testMemberProfileResponseWithImageUrlV4);
        verify(memberImageIOHelper, times(1)).deleteImage(memberProfile.getMemberProfileImage());
        verify(memberProfileRepository, times(1)).update(any(), eq(true));
    }

    @Test
    @DisplayName("파일 키가 없는 데이터로 overrideProfile V4로 프로필 덮어쓰기")
    void testOverrideProfileV4_givenNullFileKey_willReturnResponse() throws IOException {
        // given
        MemberProfile memberProfile = MemberProfile.create(testMemberId, testMemberProfileImageWithEmptyPathAndBytes, EmptyMemberProfileIntroduction.create(), testNormalUserNickname);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.empty());
        willDoNothing().given(memberImageIOHelper).validateIfImageExistsInStorage(any());
        given(memberProfileRepository.getByIdWithoutImageBytes(any())).willReturn(memberProfile);
        willDoNothing().given(memberImageIOHelper).deleteImage(any());
        given(memberProfileRepository.update(any(), eq(true))).willReturn(memberProfile);

        // when
        MemberProfileResponseWithImageUrl memberProfileResponseWithImageUrl = memberController.overrideProfile(
                new MemberProfileOverrideRecord_V4(MEMBER_BASIC_USER_UUID, null, null, MEMBER_BASIC_USER_NICKNAME));

        // then
        assertThat(memberProfileResponseWithImageUrl.id()).isEqualTo(MEMBER_BASIC_USER_UUID);
        assertThat(memberProfileResponseWithImageUrl.imageUrl()).isEqualTo(null);
        assertThat(memberProfileResponseWithImageUrl.introduction()).isEqualTo(null);
        assertThat(memberProfileResponseWithImageUrl.nickname()).isEqualTo(MEMBER_BASIC_USER_NICKNAME);
        verify(memberImageIOHelper, times(1)).deleteImage(memberProfile.getMemberProfileImage());
        verify(memberProfileRepository, times(1)).update(any(), eq(true));
    }

    @Test
    @DisplayName("존재하지 않는 아이디로 인해 overrideProfile V4로 프로필 덮어쓰기 실패")
    void testValidateMemberIdAndNicknameBeforeOverrideProfileV4_givenNotFoundId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when & then
        NotFoundEntityException notFoundEntityException = assertThrows(
                NotFoundEntityException.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV4));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("닉네임에 사용된 금지된 말로 인해 overrideProfile V4로 프로필 덮어쓰기 실패")
    void testValidateThatHasProhibitedWordV4_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(new InvalidValueException(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME, "nickname"))
                .given(nicknameValidator).validate(any());

        // when & then
        InvalidValueException invalidValueException = assertThrows(
                InvalidValueException.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV4));
        assertThat(invalidValueException.getErrorCode()).isEqualTo(GeneralErrorCode.PROHIBITED_WORD_CONTAINED_NICKNAME);
    }

    @Test
    @DisplayName("이미 존재하는 닉네임으로 인해 overrideProfile V4로 프로필 덮어쓰기 실패")
    void testValidateV4_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.of(Member.create(MemberId.generate(), testMemberActiveStatus, testNormalUserNickname)));

        // when & then
        ExistsEntityException existsEntityException = assertThrows(
                ExistsEntityException.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV4));
        assertThat(existsEntityException.getErrorCode()).isEqualTo(KernelErrorCode.EXISTS_NICKNAME);
    }

    @Test
    @DisplayName("존재하지 않는 이미지 경로로 인해 overrideProfile V4로 프로필 덮어쓰기 실패")
    void testValidateThatImagePathNotExistsV4_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        given(memberRepository.getByNickname(any())).willReturn(Optional.empty());
        willThrow(new NotFoundFileKeyOnS3Exception()).given(memberImageIOHelper).validateIfImageExistsInStorage(any());

        // when & then
        NotFoundFileKeyOnS3Exception notFoundFileKeyOnS3Exception = assertThrows(
                NotFoundFileKeyOnS3Exception.class, () -> memberController.overrideProfile(testMemberProfileOverrideRecordV4));
        assertThat(notFoundFileKeyOnS3Exception.getErrorCode()).isEqualTo(AWSErrorCode.NOT_FOUND_FILE_KEY_ON_S3);
    }

    @Test
    @DisplayName("likePost로 게시글 좋아요")
    void testLikePost_givenValidParameter_willLikePost() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isUnliked(any(), any())).willReturn(true);
        willDoNothing().given(activitySubjectPostRepository).like(any(), any());
        willDoNothing().given(applicationEventPublisher).publishEvent(any(PostLikeEvent.class));

        // when
        memberController.likePost(testMemberPostLikeRecord);

        // then
        verify(activitySubjectPostRepository, times(1)).like(any(), any());
        verify(applicationEventPublisher, times(1)).publishEvent(any(PostLikeEvent.class));
    }

    @Test
    @DisplayName("이미 좋아요를 누른 상태로 likePost로 게시글 좋아요")
    void testValidateBeforeUsingLikeOrBookmarkFunction_givenAlreadyLikedValue_willDoNothing() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isUnliked(any(), any())).willReturn(false);

        // when
        memberController.likePost(testMemberPostLikeRecord);

        // then
        verify(activitySubjectPostRepository, times(0)).like(any(), any());
        verify(applicationEventPublisher, times(0)).publishEvent(any(PostLikeEvent.class));
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 likePost 실패")
    void testValidateBeforeLikePost_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.likePost(testMemberPostLikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 게시글 아이디로 인해 likePost 실패")
    void testValidateBeforeLikePost_givenNotFoundActivitySubjectPostId_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectPost).given(memberValidationHelper).validateIfActivitySubjectPostExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.likePost(testMemberPostLikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID);
    }

    @Test
    @DisplayName("발행되지 않은 대상 게시글로 인해 likePost 실패")
    void testValidateBeforeLikePost_givenNotPublishedActivitySubjectPost_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(false);

        // when
        NotAccessibleException notFoundEntityException = assertThrows(NotAccessibleException.class,
                () -> memberController.likePost(testMemberPostLikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_POST_LIKE);
    }

    @Test
    @DisplayName("unlikePost로 게시글 좋아요 취소")
    void testUnlikePost_givenValidParameter_willUnlikePost() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isLiked(any(), any())).willReturn(true);
        willDoNothing().given(activitySubjectPostRepository).unlike(any(), any());

        // when
        memberController.unlikePost(testMemberPostUnlikeRecord);

        // then
        verify(activitySubjectPostRepository, times(1)).unlike(any(), any());
    }

    @Test
    @DisplayName("이미 좋아요를 취소한 상태로 unlikePost로 게시글 좋아요 취소")
    void testValidateBeforeUsingLikeOrBookmarkFunction_givenAlreadyUnlikedValue_willDoNothing() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isLiked(any(), any())).willReturn(false);

        // when
        memberController.unlikePost(testMemberPostUnlikeRecord);

        // then
        verify(activitySubjectPostRepository, times(0)).unlike(any(), any());
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 unlikePost 실패")
    void testValidateBeforeUnlikePost_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.unlikePost(testMemberPostUnlikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 게시글 아이디로 인해 unlikePost 실패")
    void testValidateBeforeUnlikePost_givenNotFoundActivitySubjectPostId_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectPost).given(memberValidationHelper).validateIfActivitySubjectPostExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.unlikePost(testMemberPostUnlikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID);
    }

    @Test
    @DisplayName("발행되지 않은 대상 게시글로 인해 unlikePost 실패")
    void testValidateBeforeUnlikePost_givenNotPublishedActivitySubjectPost_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(false);

        // when
        NotAccessibleException notFoundEntityException = assertThrows(NotAccessibleException.class,
                () -> memberController.unlikePost(testMemberPostUnlikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_POST_LIKE);
    }

    @Test
    @DisplayName("bookmarkPost로 게시글 북마크")
    void testBookmarkPost_givenValidParameter_willBookmarkPost() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isNotBookmarked(any(), any())).willReturn(true);
        willDoNothing().given(activitySubjectPostRepository).bookmark(any(), any());

        // when
        memberController.bookmarkPost(testMemberPostBookmarkRecord);

        // then
        verify(activitySubjectPostRepository, times(1)).bookmark(any(), any());
    }

    @Test
    @DisplayName("이미 북마크를 누른 상태로 bookmarkPost로 게시글 북마크")
    void testValidateBeforeUsingLikeOrBookmarkFunction_givenAlreadyBookmarkedValue_willDoNothing() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isNotBookmarked(any(), any())).willReturn(false);

        // when
        memberController.bookmarkPost(testMemberPostBookmarkRecord);

        // then
        verify(activitySubjectPostRepository, times(0)).bookmark(any(), any());
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 bookmarkPost 실패")
    void testValidateBeforeBookmark_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.bookmarkPost(testMemberPostBookmarkRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 게시글 아이디로 인해 bookmarkPost 실패")
    void testValidateBeforeBookmark_givenNotFoundActivitySubjectPostId_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectPost).given(memberValidationHelper).validateIfActivitySubjectPostExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.bookmarkPost(testMemberPostBookmarkRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID);
    }

    @Test
    @DisplayName("발행되지 않은 대상 게시글로 인해 bookmarkPost 실패")
    void testValidateBeforeBookmark_givenNotPublishedActivitySubjectPost_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(false);

        // when
        NotAccessibleException notFoundEntityException = assertThrows(NotAccessibleException.class,
                () -> memberController.bookmarkPost(testMemberPostBookmarkRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_POST_BOOKMARK);
    }

    @Test
    @DisplayName("cancelPostBookmark로 게시글 북마크 취소")
    void testCancelPostBookmark_givenValidParameter_willCancelPostBookmark() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isBookmarked(any(), any())).willReturn(true);
        willDoNothing().given(activitySubjectPostRepository).cancelBookmark(any(), any());

        // when
        memberController.cancelPostBookmark(testMemberPostBookmarkCancelRecord);

        // then
        verify(activitySubjectPostRepository, times(1)).cancelBookmark(any(), any());
    }

    @Test
    @DisplayName("이미 북마크를 취소한 상태로 cancelPostBookmark로 게시글 북마크 취소")
    void testValidateBeforeUsingLikeOrBookmarkFunction_givenAlreadyCancelledBookmarkValue_willDoNothing() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isBookmarked(any(), any())).willReturn(false);

        // when
        memberController.cancelPostBookmark(testMemberPostBookmarkCancelRecord);

        // then
        verify(activitySubjectPostRepository, times(0)).cancelBookmark(any(), any());
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 cancelPostBookmark 실패")
    void testValidateBeforeCancelBookmark_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.cancelPostBookmark(testMemberPostBookmarkCancelRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 게시글 아이디로 인해 cancelPostBookmark 실패")
    void testValidateBeforeCancelBookmark_givenNotFoundActivitySubjectPostId_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectPost).given(memberValidationHelper).validateIfActivitySubjectPostExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.cancelPostBookmark(testMemberPostBookmarkCancelRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID);
    }

    @Test
    @DisplayName("발행되지 않은 대상 게시글로 인해 cancelPostBookmark 실패")
    void testValidateBeforeCancelBookmark_givenNotPublishedActivitySubjectPost_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(false);

        // when
        NotAccessibleException notFoundEntityException = assertThrows(NotAccessibleException.class,
                () -> memberController.cancelPostBookmark(testMemberPostBookmarkCancelRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_POST_BOOKMARK);
    }

    @Test
    @DisplayName("likeComment로 댓글 좋아요")
    void testLikeComment_givenValidParameter_willLikeComment() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());
        given(activitySubjectCommentRepository.isUnliked(any(), any())).willReturn(true);
        willDoNothing().given(activitySubjectCommentRepository).like(any(), any());
        willDoNothing().given(applicationEventPublisher).publishEvent(any(CommentLikeEvent.class));

        // when
        memberController.likeComment(testMemberCommentLikeRecord);

        // then
        verify(activitySubjectCommentRepository, times(1)).like(any(), any());
        verify(applicationEventPublisher, times(1)).publishEvent(any(CommentLikeEvent.class));
    }

    @Test
    @DisplayName("이미 좋아요를 누른 상태로 likeComment로 댓글 좋아요")
    void testValidateBeforeLikeOrUnlikeComment_givenAlreadyLikedValue_willDoNothing() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());
        given(activitySubjectCommentRepository.isUnliked(any(), any())).willReturn(false);

        // when
        memberController.likeComment(testMemberCommentLikeRecord);

        // then
        verify(activitySubjectCommentRepository, times(0)).like(any(), any());
        verify(applicationEventPublisher, times(0)).publishEvent(any(CommentLikeEvent.class));
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 likeComment 실패")
    void testValidateBeforeLikeComment_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.likeComment(testMemberCommentLikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 댓글 아이디로 인해 likeComment 실패")
    void testValidateBeforeLikeComment_givenNotFoundActivitySubjectPostId_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectComment).given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.likeComment(testMemberCommentLikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_COMMENT_ID);
    }

    @Nested
    @DisplayName("chooseComment로 댓글 채택")
    class ChooseCommentTest {
        private void givenValidChoice() {
            willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
            willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
            willDoNothing().given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());
            willDoNothing().given(memberValidationHelper).validateIfMemberWrotePost(any(), any());
            given(activitySubjectPostRepository.isInQnaPrimaryCategory(any())).willReturn(true);
            given(activitySubjectCommentRepository.isWrittenByMember(any(), any())).willReturn(false);
            given(activitySubjectCommentRepository.isDeleted(any())).willReturn(false);
            given(activitySubjectPostCacheRepository.hasChosenCommentWithDifferentPath(any())).willReturn(false);
            willDoNothing().given(activitySubjectPostCacheRepository).cacheBeforeChoose(any());
        }

        @Test
        @DisplayName("유효한 파라미터로 댓글 채택 활동 수행")
        void testChooseComment_givenValidParameter_willProcessAction() {
            // given
            givenValidChoice();

            // when
            memberController.chooseComment(testMemberCommentChooseRecord);

            // then
            verify(activitySubjectPostCacheRepository, times(1)).cacheBeforeChoose(any());
            verify(activitySubjectCommentRepository, times(1)).choose(any());
            verify(applicationEventPublisher, times(1)).publishEvent(any(CommentChooseRollbackEvent.class));
            verify(applicationEventPublisher, times(1)).publishEvent(any(CommentChooseEvent.class));
        }

        @Test
        @DisplayName("존재하지 않는 회원으로 인해 예외 반환")
        void testChooseComment_givenNotFoundMemberId_willThrowException() {
            // given
            willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

            // when
            NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
        }

        @Test
        @DisplayName("존재하지 않는 대상 게시글로 인해 예외 반환")
        void testChooseComment_givenNotFoundActivitySubjectPost_willThrowException() {
            // given
            willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
            willThrow(notFoundEntityExceptionForActivitySubjectPost).given(memberValidationHelper).validateIfActivitySubjectPostExists(any());

            // when
            NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID);
        }

        @Test
        @DisplayName("존재하지 않는 대상 댓글로 인해 예외 반환")
        void testChooseComment_givenNotFoundActivitySubjectComment_willThrowException() {
            // given
            willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
            willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
            willThrow(notFoundEntityExceptionForActivitySubjectComment).given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());

            // when
            NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_COMMENT_ID);
        }

        @Test
        @DisplayName("게시글 작성자가 아닌 회원으로 인해 예외 반환")
        void testChooseComment_givenMemberNotWrotePost_willThrowException() {
            // given
            givenValidChoice();
            willThrow(new NotAccessibleException(NOT_ACCESSIBLE_COMMENT_CHOICE, "activitySubjectPostId", "postId"))
                    .given(memberValidationHelper).validateIfMemberWrotePost(any(), any());

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_CHOICE);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
        }

        @Test
        @DisplayName("Q&A 카테고리가 아닌 게시글로 인해 예외 반환")
        void testChooseComment_givenPostNotInQnaCategory_willThrowException() {
            // given
            givenValidChoice();
            given(activitySubjectPostRepository.isInQnaPrimaryCategory(any())).willReturn(false);

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_CHOICE);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
        }

        @Test
        @DisplayName("깊이가 2인 댓글로 인해 예외 반환")
        void testChooseComment_givenNestedComment_willThrowException() {
            // given
            givenValidChoice();

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberController.chooseComment(
                            new MemberCommentChooseRecord(MEMBER_BASIC_USER_UUID, TEST_POST_ULID, TEST_COMMENT_PATH)));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_CHOICE);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
        }

        @Test
        @DisplayName("회원 본인이 작성한 댓글로 인해 예외 반환")
        void testChooseComment_givenCommentWrittenByMember_willThrowException() {
            // given
            givenValidChoice();
            given(activitySubjectCommentRepository.isWrittenByMember(any(), any())).willReturn(true);

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_CHOICE);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
        }

        @Test
        @DisplayName("탈퇴한 저자의 댓글로 인해 예외 반환")
        void testChooseComment_givenWithdrawnAuthor_willThrowException() {
            // given
            givenValidChoice();
            given(activitySubjectCommentRepository.isAuthorWithdrawn(any())).willReturn(true);

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_CHOICE);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
        }

        @Test
        @DisplayName("삭제된 댓글로 인해 예외 반환")
        void testChooseComment_givenDeletedComment_willThrowException() {
            // given
            givenValidChoice();
            given(activitySubjectCommentRepository.isDeleted(any())).willReturn(true);

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_CHOICE);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
        }

        @Test
        @DisplayName("이미 채택된 다른 댓글로 인해 예외 반환")
        void testChooseComment_givenAlreadyChosenOtherComment_willThrowException() {
            // given
            givenValidChoice();
            given(activitySubjectPostCacheRepository.hasChosenCommentWithDifferentPath(any())).willReturn(true);

            // when
            ExistsValueException exception = assertThrows(ExistsValueException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(EXISTS_CHOSEN_COMMENT);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
            verify(applicationEventPublisher, times(0)).publishEvent(any(CommentChooseEvent.class));
        }

        @Test
        @DisplayName("동시 채택 경합에서 다른 댓글이 먼저 캐시를 선점하여 예외 반환")
        void testChooseComment_givenCacheClaimedByOtherComment_willThrowException() {
            // given
            givenValidChoice();
            willThrow(new ExistsValueException(EXISTS_CHOSEN_COMMENT, "activitySubjectCommentPath"))
                    .given(activitySubjectPostCacheRepository).cacheBeforeChoose(any());

            // when
            ExistsValueException exception = assertThrows(ExistsValueException.class,
                    () -> memberController.chooseComment(testMemberCommentChooseRecord));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(EXISTS_CHOSEN_COMMENT);
            verify(activitySubjectCommentRepository, times(0)).choose(any());
            verify(applicationEventPublisher, times(1)).publishEvent(any(CommentChooseRollbackEvent.class));
            verify(applicationEventPublisher, times(0)).publishEvent(any(CommentChooseEvent.class));
        }
    }

    @Test
    @DisplayName("unlikeComment로 댓글 좋아요 취소")
    void testUnlikeComment_givenValidParameter_willUnlikeComment() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());
        given(activitySubjectCommentRepository.isLiked(any(), any())).willReturn(true);
        willDoNothing().given(activitySubjectCommentRepository).unlike(any(),any());

        // when
        memberController.unlikeComment(testMemberCommentUnlikeRecord);

        // then
        verify(activitySubjectCommentRepository, times(1)).unlike(any(), any());
    }

    @Test
    @DisplayName("이미 좋아요를 취소한 상태로 unlikeComment로 댓글 좋아요 취소")
    void testValidateBeforeLikeOrUnlikeComment_givenAlreadyUnlikedValue_willDoNothing() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());
        given(activitySubjectCommentRepository.isLiked(any(), any())).willReturn(false);

        // when
        memberController.unlikeComment(testMemberCommentUnlikeRecord);

        // then
        verify(activitySubjectCommentRepository, times(0)).unlike(any(), any());
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 unlikeComment 실패")
    void testValidateBeforeUnlikeComment_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.unlikeComment(testMemberCommentUnlikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 댓글 아이디로 인해 unlikeComment 실패")
    void testValidateBeforeUnlikeComment_givenNotFoundActivitySubjectPostId_willThrowException() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectComment).given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.unlikeComment(testMemberCommentUnlikeRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_COMMENT_ID);
    }

    @Test
    @DisplayName("파일 키를 포함해서 존재하는 모든 데이터로 reportProposalOrBug V2로 건의 및 버그 제보")
    void testReportProposalOrBugV2_givenExistedFileKeys_willReportProposalOrBug() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(reportRepository).reportProposalOrBug(any(), any());

        // when
        memberController.reportProposalOrBug(testProposalOrBugReportRecord_v2);

        // then
        verify(reportRepository, times(1)).reportProposalOrBug(any(), any());
    }

    @Test
    @DisplayName("파일 키를 제외한 존재하는 모든 데이터로 reportProposalOrBug V2로 건의 및 버그 제보")
    void testReportProposalOrBugV2_givenExistedDataExceptOfFileKeys_willReportProposalOrBug() {
        // given
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(reportRepository).reportProposalOrBug(any(), any());

        // when
        memberController.reportProposalOrBug(new ProposalOrBugReportRecord_V2(MEMBER_BASIC_USER_UUID, TEST_REPORT_TITLE, TEST_REPORT_CONTENT, null));

        // then
        verify(reportRepository, times(1)).reportProposalOrBug(any(), any());
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 reportProposalOrBug V2로 건의 및 버그 제보 실패")
    void testReportProposalOrBugV2_givenNotFoundMemberId_willThrowException() {
        // given
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.reportProposalOrBug(testProposalOrBugReportRecord_v2));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("reportPostAbuse로 게시글 신고")
    void testReportPostAbuse_givenValidPostAbuseReportRecord_willDoNothing() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(reportRepository.isMemberAbusePost(any(), any())).willReturn(false);
        given(reportRepository.reportPostAbuse(any(), any())).willReturn(testReportTime);
        willDoNothing().given(applicationEventPublisher).publishEvent(any(PostAbuseReportEvent.class));

        // when
        memberController.reportPostAbuse(testPostAbuseReportRecord);

        // then
        verify(reportRepository, times(1)).reportPostAbuse(any(), any());
        verify(applicationEventPublisher, times(1)).publishEvent(any(PostAbuseReportEvent.class));
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 reportPostAbuse로 게시글 신고 실패")
    void testReportPostAbuse_givenNotFoundMemberId_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.reportPostAbuse(testPostAbuseReportRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 게시글 아이디로 인해 reportPostAbuse로 게시글 신고 실패")
    void testReportPostAbuse_givenNotFoundActivitySubjectPostId_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectPost).given(memberValidationHelper).validateIfActivitySubjectPostExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.reportPostAbuse(testPostAbuseReportRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_POST_ID);
    }

    @Test
    @DisplayName("발행되지 않은 대상 게시글로 인해 reportPostAbuse로 게시글 신고 실패")
    void testReportPostAbuse_givenNotPublishedActivitySubjectPost_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(false);

        // when
        NotAccessibleException notAccessibleException = assertThrows(NotAccessibleException.class,
                () -> memberController.reportPostAbuse(testPostAbuseReportRecord));

        // then
        assertThat(notAccessibleException.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_POST_REPORT_FOR_ABUSE);
    }

    @Test
    @DisplayName("회원 본인이 작성한 게시글로 인해 reportPostAbuse로 게시글 신고 실패")
    void testReportPostAbuse_givenPostWrittenByMember_willThrowException() {
        // given
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(activitySubjectPostRepository.isWrittenByMember(any(), any())).willReturn(true);

        // when
        NotAccessibleException notAccessibleException = assertThrows(NotAccessibleException.class,
                () -> memberController.reportPostAbuse(testPostAbuseReportRecord));

        // then
        assertThat(notAccessibleException.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_POST_REPORT_FOR_ABUSE);
        verify(reportRepository, times(0)).reportPostAbuse(any(), any());
    }

    @Test
    @DisplayName("이미 존재하는 게시글 신고로 인해 reportPostAbuse로 게시글 신고 실패")
    void testReportPostAbuse_givenExistedPostAbuse_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());
        given(activitySubjectPostRepository.isPublished(any())).willReturn(true);
        given(reportRepository.isMemberAbusePost(any(), any())).willReturn(true);

        // when
        ExistsEntityException existsEntityException = assertThrows(ExistsEntityException.class,
                () -> memberController.reportPostAbuse(testPostAbuseReportRecord));

        // then
        assertThat(existsEntityException.getErrorCode()).isEqualTo(EXISTS_POST_ABUSE_REPORT);
    }

    @Test
    @DisplayName("reportCommentAbuse로 댓글 신고")
    void testReportCommentAbuse_givenValidCommentAbuseReportRecord_willDoNothing() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());
        given(reportRepository.isMemberAbuseComment(any(), any())).willReturn(false);
        given(reportRepository.reportCommentAbuse(any(), any())).willReturn(testReportTime);

        // when
        memberController.reportCommentAbuse(testCommentAbuseReportRecord);

        // then
        verify(reportRepository, times(1)).reportCommentAbuse(any(), any());
        verify(applicationEventPublisher, times(1)).publishEvent(any(CommentAbuseReportEvent.class));
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 reportCommentAbuse로 댓글 신고 실패")
    void testReportCommentAbuse_givenNotFoundMemberId_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.reportCommentAbuse(testCommentAbuseReportRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 대상 댓글 아이디로 인해 reportCommentAbuse로 댓글 신고 실패")
    void testReportCommentAbuse_givenNotFoundActivitySubjectCommentId_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willThrow(notFoundEntityExceptionForActivitySubjectComment).given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.reportCommentAbuse(testCommentAbuseReportRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_ACTIVITY_SUBJECT_COMMENT_ID);
    }

    @Test
    @DisplayName("회원 본인이 작성한 댓글로 인해 reportCommentAbuse로 댓글 신고 실패")
    void testReportCommentAbuse_givenCommentWrittenByMember_willThrowException() {
        // given
        given(activitySubjectCommentRepository.isWrittenByMember(any(), any())).willReturn(true);

        // when
        NotAccessibleException notAccessibleException = assertThrows(NotAccessibleException.class,
                () -> memberController.reportCommentAbuse(testCommentAbuseReportRecord));

        // then
        assertThat(notAccessibleException.getErrorCode()).isEqualTo(NOT_ACCESSIBLE_COMMENT_REPORT_FOR_ABUSE);
        verify(reportRepository, times(0)).reportCommentAbuse(any(), any());
    }

    @Test
    @DisplayName("이미 존재하는 댓글 신고로 인해 reportCommentAbuse로 댓글 신고 실패")
    void testReportCommentAbuse_givenExistedCommentAbuse_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willDoNothing().given(memberValidationHelper).validateIfMemberExists(any());
        willDoNothing().given(memberValidationHelper).validateIfActivitySubjectCommentExists(any());
        given(reportRepository.isMemberAbuseComment(any(), any())).willReturn(true);

        // when
        ExistsEntityException existsEntityException = assertThrows(ExistsEntityException.class,
                () -> memberController.reportCommentAbuse(testCommentAbuseReportRecord));

        // then
        assertThat(existsEntityException.getErrorCode()).isEqualTo(EXISTS_COMMENT_ABUSE_REPORT);
    }

    @Test
    @DisplayName("withdraw로 회원 탈퇴")
    void testWithdraw_givenMemberId_willWithdrawMember() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN, ACCESS)).willReturn(MEMBER_BASIC_USER_UUID);
        given(memberJpaRepository.existsByUuid(MEMBER_BASIC_USER_UUID)).willReturn(true);
        willDoNothing().given(memberSocialTranslator).validateIfSocialAccountDeletable(SocialProvider.KAKAO.getValue(), MEMBER_BASIC_USER_UUID);
        given(memberSocialTranslator.getSocialAccessToken(any(), any())).willReturn(TEST_SOCIAL_KAKAO_SOCIAL_ACCESS_TOKEN);
        willDoNothing().given(memberRepository).withdraw(any(), any(), any());

        // when
        memberController.withdraw(testKakaoMemberWithdrawalRecord);

        // then
        verify(memberSocialTranslator, times(1)).validateIfSocialAccountDeletable(SocialProvider.KAKAO.getValue(), MEMBER_BASIC_USER_UUID);
        verify(memberRepository, times(1)).withdraw(any(), any(), any());
        verify(applicationEventPublisher, times(1)).publishEvent(any(SocialAccessRevokeTask.class));
        verify(applicationEventPublisher, times(1)).publishEvent(any(AccessTokenBlacklistTask.class));
    }

    @Test
    @DisplayName("일반 회원으로 withdraw로 활동 수행")
    void testWithdraw_givenBasicMember_willProcessAction() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN, ACCESS)).willReturn(MEMBER_BASIC_USER_UUID);

        // when
        memberController.withdraw(testBasicMemberWithdrawalRecord);

        // then
        verify(memberSocialTranslator, times(1)).validateIfSocialAccountAbsent(MEMBER_BASIC_USER_UUID);
        verify(memberSocialTranslator, times(0)).getSocialAccessToken(any(), any());
        verify(memberRepository, times(1)).withdraw(any(), any(), any());
        verify(applicationEventPublisher, times(0)).publishEvent(any(SocialAccessRevokeTask.class));
        verify(applicationEventPublisher, times(1)).publishEvent(any(AccessTokenBlacklistTask.class));
    }

    @Test
    @DisplayName("인증 정보가 없는 소셜 회원으로 withdraw로 예외 반환")
    void testWithdraw_givenSocialMemberWithoutAuthInfo_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN, ACCESS)).willReturn(MEMBER_BASIC_USER_UUID);
        willThrow(new SocialActionRequiredException(SocialIdentityErrorCode.SOCIAL_WITHDRAWAL_REQUIRED))
                .given(memberSocialTranslator).validateIfSocialAccountAbsent(MEMBER_BASIC_USER_UUID);

        // when
        SocialActionRequiredException socialActionRequiredException = assertThrows(SocialActionRequiredException.class,
                () -> memberController.withdraw(testBasicMemberWithdrawalRecord));

        // then
        assertThat(socialActionRequiredException.getErrorCode()).isEqualTo(SocialIdentityErrorCode.SOCIAL_WITHDRAWAL_REQUIRED);
        verify(memberRepository, times(0)).withdraw(any(), any(), any());
        verify(applicationEventPublisher, times(0)).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("탈퇴할 수 없는 소셜 계정으로 인해 withdraw로 예외 반환")
    void testWithdraw_givenNotDeletableSocialAccount_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN, ACCESS)).willReturn(MEMBER_BASIC_USER_UUID);
        willThrow(new SocialAccountConflictException(SocialIdentityErrorCode.PROVIDER_MISMATCH))
                .given(memberSocialTranslator).validateIfSocialAccountDeletable(SocialProvider.KAKAO.getValue(), MEMBER_BASIC_USER_UUID);

        // when
        SocialAccountConflictException socialAccountConflictException = assertThrows(SocialAccountConflictException.class,
                () -> memberController.withdraw(testKakaoMemberWithdrawalRecord));

        // then
        assertThat(socialAccountConflictException.getErrorCode()).isEqualTo(SocialIdentityErrorCode.PROVIDER_MISMATCH);
        verify(memberRepository, times(0)).withdraw(any(), any(), any());
        verify(applicationEventPublisher, times(0)).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("존재하지 않는 회원으로 인해 withdraw로 오류 발생")
    void testWithdraw_givenNotFoundMemberId_willThrowException() {
        // given
        given(jwtTokenProvider.getMemberUuidFromToken(any(), eq(ACCESS))).willReturn(MEMBER_BASIC_USER_UUID);
        willThrow(notFoundEntityExceptionForMember).given(memberValidationHelper).validateIfMemberExists(any());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> memberController.withdraw(testKakaoMemberWithdrawalRecord));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_MEMBER_ID);
    }

    @Nested
    @DisplayName("유효하지 않은 인증 코드 및 인증 제공자로 인해 withdraw로 예외 반환")
    class InvalidWithdrawCallTests {
        @Test
        @DisplayName("인증 제공자가 null인 요청으로 예외 반환")
        void testWithdraw_givenInvalidAuthCodeOrAuthProviderWithNullProvider_willThrowException() {
            // given
            given(jwtTokenProvider.getMemberUuidFromToken(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN, ACCESS)).willReturn(MEMBER_BASIC_USER_UUID);
            given(memberJpaRepository.existsByUuid(MEMBER_BASIC_USER_UUID)).willReturn(true);

            // when
            InvalidValueException invalidValueException = assertThrows(InvalidValueException.class,
                    () -> memberController.withdraw(
                            new MemberWithdrawalRecord(
                                    TEST_SOCIAL_KAKAO_CODE,
                                    null,
                                    MEMBER_WITHDRAW_BASIC_USER_REASON,
                                    MEMBER_WITHDRAW_BASIC_USER_OPINION,
                                    MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN)));

            // then
            assertThat(invalidValueException.getErrorCode()).isEqualTo(MISMATCHED_AUTH_INFO);
        }

        @Test
        @DisplayName("인증 코드가 null인 요청으로 예외 반환")
        void testWithdraw_givenInvalidAuthCodeOrAuthProviderWithNullCode_willThrowException() {
            // given
            given(jwtTokenProvider.getMemberUuidFromToken(MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN, ACCESS)).willReturn(MEMBER_BASIC_USER_UUID);
            given(memberJpaRepository.existsByUuid(MEMBER_BASIC_USER_UUID)).willReturn(true);

            // when
            InvalidValueException invalidValueException = assertThrows(InvalidValueException.class,
                    () -> memberController.withdraw(new MemberWithdrawalRecord(
                            null,
                            SocialProvider.KAKAO.getValue(),
                            MEMBER_WITHDRAW_BASIC_USER_REASON,
                            MEMBER_WITHDRAW_BASIC_USER_OPINION,
                            MEMBER_AUTH_BASIC_USER_ACCESS_TOKEN)));

            // then
            assertThat(invalidValueException.getErrorCode()).isEqualTo(MISMATCHED_AUTH_INFO);
        }
    }

    @Nested
    @DisplayName("삭제된 게시글에 대한 회원 활동 거부")
    class RejectActivityOnDeletedPostTest {
        @ParameterizedTest(name = "{0}")
        @MethodSource("kr.modusplant.domains.member.adapter.controller.MemberControllerTest#provideActivitiesOnPost")
        @DisplayName("삭제된 게시글에 대한 회원 활동 시 저장과 이벤트 발행 없이 예외 반환")
        void testActivity_givenDeletedPost_willThrowException(String activityName, Consumer<MemberController> activity) {
            // given
            willThrow(new NotAccessibleException(
                    PostErrorCode.SOFTLY_DELETED_POST, "activitySubjectPostId", TEST_POST_ULID))
                    .given(memberValidationHelper).validateIfActivitySubjectPostIsNotDeleted(any());

            // when
            NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                    () -> activity.accept(memberController));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
            verifyNoInteractions(activitySubjectPostRepository, activitySubjectCommentRepository,
                    activitySubjectPostCacheRepository, reportRepository, applicationEventPublisher);
        }
    }

    private static Stream<Arguments> provideActivitiesOnPost() {
        return Stream.of(
                createActivityArguments("게시글 좋아요", controller -> controller.likePost(testMemberPostLikeRecord)),
                createActivityArguments("게시글 좋아요 취소", controller -> controller.unlikePost(testMemberPostUnlikeRecord)),
                createActivityArguments("게시글 북마크", controller -> controller.bookmarkPost(testMemberPostBookmarkRecord)),
                createActivityArguments("게시글 북마크 취소",
                        controller -> controller.cancelPostBookmark(testMemberPostBookmarkCancelRecord)),
                createActivityArguments("댓글 좋아요", controller -> controller.likeComment(testMemberCommentLikeRecord)),
                createActivityArguments("댓글 좋아요 취소", controller -> controller.unlikeComment(testMemberCommentUnlikeRecord)),
                createActivityArguments("댓글 채택", controller -> controller.chooseComment(testMemberCommentChooseRecord)),
                createActivityArguments("게시글 신고", controller -> controller.reportPostAbuse(testPostAbuseReportRecord)),
                createActivityArguments("댓글 신고", controller -> controller.reportCommentAbuse(testCommentAbuseReportRecord)));
    }

    private static Arguments createActivityArguments(String activityName, Consumer<MemberController> activity) {
        return Arguments.of(activityName, activity);
    }
}
