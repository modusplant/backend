package kr.modusplant.domains.member.adapter.controller;

import kr.modusplant.domains.account.social.domain.task.SocialAccessRevokeTask;
import kr.modusplant.domains.member.adapter.helper.MemberImageIOHelper;
import kr.modusplant.domains.member.adapter.helper.MemberValidationHelper;
import kr.modusplant.domains.member.adapter.translator.MemberSocialTranslator;
import kr.modusplant.domains.member.domain.aggregate.Member;
import kr.modusplant.domains.member.domain.aggregate.MemberProfile;
import kr.modusplant.domains.member.domain.aggregate.ProposalOrBugReport;
import kr.modusplant.domains.member.domain.entity.MemberProfileImage;
import kr.modusplant.domains.member.domain.entity.ProposalOrBugReportImage;
import kr.modusplant.domains.member.domain.event.*;
import kr.modusplant.domains.member.domain.vo.*;
import kr.modusplant.domains.member.usecase.port.mapper.MemberProfileMapper;
import kr.modusplant.domains.member.usecase.port.mapper.ProposalOrBugReportMapper;
import kr.modusplant.domains.member.usecase.port.repository.*;
import kr.modusplant.domains.member.usecase.record.*;
import kr.modusplant.domains.member.usecase.response.*;
import kr.modusplant.infrastructure.jwt.enums.JwtTokenType;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.infrastructure.jwt.task.AccessTokenBlacklistTask;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.ExistsValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.NotAccessibleException;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import kr.modusplant.shared.kernel.validator.NicknameValidator;
import kr.modusplant.shared.library.jpa.exception.ExistsEntityException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.*;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;

@SuppressWarnings("LoggingSimilarMessage")
@RequiredArgsConstructor
@Service
@Transactional
@Slf4j
public class MemberController {
    private final JwtTokenProvider jwtTokenProvider;
    private final ProhibitedWordHolder prohibitedWordHolder;
    private final NicknameValidator nicknameValidator;
    private final MemberImageIOHelper memberImageIOHelper;
    private final MemberValidationHelper memberValidationHelper;
    private final MemberProfileMapper memberProfileMapper;
    private final ProposalOrBugReportMapper proposalOrBugReportMapper;
    private final MemberSocialTranslator memberSocialTranslator;
    private final MemberRepository memberRepository;
    private final MemberProfileRepository memberProfileRepository;
    private final ActivitySubjectPostRepository activitySubjectPostRepository;
    private final ActivitySubjectCommentRepository activitySubjectCommentRepository;
    private final ActivitySubjectPostCacheRepository activitySubjectPostCacheRepository;
    private final ReportRepository reportRepository;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional(readOnly = true)
    public boolean checkExistedNickname(MemberNicknameCheckRecord record) {
        Nickname nickname = Nickname.create(record.nickname());
        nicknameValidator.validate(nickname);
        return memberRepository.isNicknameExist(nickname);
    }

    @Transactional(readOnly = true)
    public MemberProfileResponseWithImageUrl getProfile(MemberProfileGetRecord record) throws IOException {
        MemberId memberId = MemberId.fromUuid(record.id());
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfMemberProfileExists(memberId);

        MemberProfile memberProfile = memberProfileRepository.getByIdWithoutImageBytes(memberId);
        return (MemberProfileResponseWithImageUrl) memberProfileMapper.toMemberProfileResponse(memberProfile, true);
    }

    @Transactional(readOnly = true)
    public MemberRoleResponse getRole(MemberRoleGetRecord record) {
        MemberId memberId = MemberId.fromUuid(record.id());
        memberValidationHelper.validateIfMemberExists(memberId);

        Role role = memberRepository.getRole(memberId);
        return new MemberRoleResponse(role.name());
    }

    public MemberProfilePrepareResponse prepareMemberProfileImage(MemberProfileImagePrepareRecord_V2 record) throws IOException {
        MemberId memberId = MemberId.fromUuid(record.id());
        MemberProfileImageFileName memberProfileImageFileName = MemberProfileImageFileName.create(record.filename());
        memberValidationHelper.validateIfMemberExists(memberId);

        MemberProfile existingMemberProfile = memberProfileRepository.getByIdWithoutImageBytes(memberId);
        memberImageIOHelper.deleteImage(existingMemberProfile.getMemberProfileImage());
        existingMemberProfile.clearImage();
        memberProfileRepository.update(existingMemberProfile, false);

        MemberProfileImagePath memberProfileImagePath =
                MemberProfileImagePath.create(memberId, memberProfileImageFileName);
        return memberProfileMapper.toMemberProfilePrepareResponse(
                memberProfileImagePath,
                memberImageIOHelper.issueStorageUrl(memberProfileImagePath, record.contentType()));
    }

    public MemberProfileResponseWithImagePath overrideProfile(MemberProfileOverrideRecord_V3 record) throws IOException {
        MemberId memberId = MemberId.fromUuid(record.id());
        Nickname memberNickname = Nickname.create(record.nickname());
        nicknameValidator.validate(memberNickname);
        MemberProfileImage memberProfileImage = MemberProfileImage.create(
                MemberProfileImagePath.create(record.fileKey()),
                MemberProfileImageBytes.create(null)
        );
        validateBeforeOverrideProfile(memberId, memberNickname, memberProfileImage);

        MemberProfile memberProfile = memberProfileRepository.getByIdWithoutImageBytes(memberId);
        memberImageIOHelper.deleteImage(memberProfile.getMemberProfileImage());

        MemberProfileIntroduction memberProfileIntroduction =
                MemberProfileIntroduction.create(prohibitedWordHolder.maskProhibitedWord(record.introduction()));
        memberProfile = MemberProfile.create(
                memberId, memberProfileImage, memberProfileIntroduction, memberNickname);

        return (MemberProfileResponseWithImagePath)
                memberProfileMapper.toMemberProfileResponse(
                        memberProfileRepository.update(memberProfile, true), false);
    }

    public MemberProfileResponseWithImageUrl overrideProfile(MemberProfileOverrideRecord_V4 record) throws IOException {
        MemberId memberId = MemberId.fromUuid(record.id());
        Nickname memberNickname = Nickname.create(record.nickname());
        nicknameValidator.validate(memberNickname);
        MemberProfileImage memberProfileImage = MemberProfileImage.create(
                MemberProfileImagePath.create(record.fileKey()),
                MemberProfileImageBytes.create(null)
        );
        validateBeforeOverrideProfile(memberId, memberNickname, memberProfileImage);

        MemberProfile memberProfile = memberProfileRepository.getByIdWithoutImageBytes(memberId);
        memberImageIOHelper.deleteImage(memberProfile.getMemberProfileImage());

        MemberProfileIntroduction memberProfileIntroduction =
                MemberProfileIntroduction.create(prohibitedWordHolder.maskProhibitedWord(record.introduction()));
        memberProfile = MemberProfile.create(
                memberId, memberProfileImage, memberProfileIntroduction, memberNickname);

        return (MemberProfileResponseWithImageUrl)
                memberProfileMapper.toMemberProfileResponse(
                        memberProfileRepository.update(memberProfile, true), true);
    }

    public void likePost(MemberPostLikeRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectPostId activitySubjectPostId = ActivitySubjectPostId.create(record.postUlid());
        validateBeforeLikePost(memberId, activitySubjectPostId);

        if (activitySubjectPostRepository.isUnliked(memberId, activitySubjectPostId)) {
            activitySubjectPostRepository.like(memberId, activitySubjectPostId);
            applicationEventPublisher.publishEvent(
                    PostLikeEvent.create(memberId.getValue(), activitySubjectPostId.getValue()));
        }
    }

    public void unlikePost(MemberPostUnlikeRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectPostId activitySubjectPostId = ActivitySubjectPostId.create(record.postUlid());
        validateBeforeUnlikePost(memberId, activitySubjectPostId);

        if (activitySubjectPostRepository.isLiked(memberId, activitySubjectPostId)) {
            activitySubjectPostRepository.unlike(memberId, activitySubjectPostId);
        }
    }

    public void bookmarkPost(MemberPostBookmarkRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectPostId activitySubjectPostId = ActivitySubjectPostId.create(record.postUlid());
        validateBeforeBookmarkOrCancelPostBookmark(memberId, activitySubjectPostId);

        if (activitySubjectPostRepository.isNotBookmarked(memberId, activitySubjectPostId)) {
            activitySubjectPostRepository.bookmark(memberId, activitySubjectPostId);
        }
    }

    public void cancelPostBookmark(MemberPostBookmarkCancelRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectPostId activitySubjectPostId = ActivitySubjectPostId.create(record.postUlid());
        validateBeforeBookmarkOrCancelPostBookmark(memberId, activitySubjectPostId);

        if (activitySubjectPostRepository.isBookmarked(memberId, activitySubjectPostId)) {
            activitySubjectPostRepository.cancelBookmark(memberId, activitySubjectPostId);
        }
    }

    public void likeComment(MemberCommentLikeRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectCommentId activitySubjectCommentId = ActivitySubjectCommentId.create(
                ActivitySubjectPostId.create(record.postUlid()), ActivitySubjectCommentPath.create(record.path()));
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectCommentId.getActivitySubjectPostId());
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectCommentId.getActivitySubjectPostId());
        memberValidationHelper.validateIfActivitySubjectCommentExists(activitySubjectCommentId);

        if (activitySubjectCommentRepository.isUnliked(memberId, activitySubjectCommentId)) {
            activitySubjectCommentRepository.like(memberId, activitySubjectCommentId);
            applicationEventPublisher.publishEvent(
                    CommentLikeEvent.create(
                            memberId.getValue(),
                            activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                            activitySubjectCommentId.getActivitySubjectCommentPath().getValue()
                    )
            );
        }
    }

    public void unlikeComment(MemberCommentUnlikeRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectCommentId activitySubjectCommentId = ActivitySubjectCommentId.create(
                ActivitySubjectPostId.create(record.postUlid()), ActivitySubjectCommentPath.create(record.path()));
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectCommentId.getActivitySubjectPostId());
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectCommentId.getActivitySubjectPostId());
        memberValidationHelper.validateIfActivitySubjectCommentExists(activitySubjectCommentId);

        if (activitySubjectCommentRepository.isLiked(memberId, activitySubjectCommentId)) {
            activitySubjectCommentRepository.unlike(memberId, activitySubjectCommentId);
        }
    }

    public void chooseComment(MemberCommentChooseRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectCommentId activitySubjectCommentId = ActivitySubjectCommentId.create(
                ActivitySubjectPostId.create(record.postUlid()), ActivitySubjectCommentPath.create(record.path()));
        validateBeforeChooseComment(memberId, activitySubjectCommentId);

        applicationEventPublisher.publishEvent(
                CommentChooseRollbackEvent.create(
                        activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                        activitySubjectCommentId.getActivitySubjectCommentPath().getValue()
                )
        );
        activitySubjectPostCacheRepository.cacheBeforeChoose(activitySubjectCommentId);
        activitySubjectCommentRepository.choose(activitySubjectCommentId);
        applicationEventPublisher.publishEvent(
                CommentChooseEvent.create(
                        memberId.getValue(),
                        activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                        activitySubjectCommentId.getActivitySubjectCommentPath().getValue()
                )
        );
    }

    public ProposalOrBugReportPrepareResponse prepareProposalOrBugReportImage(ProposalOrBugReportImagePrepareRecord_V2 record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        List<String> filenames = record.filenames();
        List<String> contentTypes = record.contentTypes();
        validateBeforePrepareProposalOrBugReportImage(memberId, filenames, contentTypes);

        List<ProposalOrBugReportImageFileName> proposalOrBugReportImageFileNames = filenames.stream()
                .map(ProposalOrBugReportImageFileName::create)
                .toList();
        if (proposalOrBugReportImageFileNames.stream().distinct().count() != proposalOrBugReportImageFileNames.size()) {
            throw new InvalidValueException(DUPLICATED_REPORT_IMAGE_FILE_NAME, "filenames");
        }

        ReportId reportId = ReportId.generate();
        List<ProposalOrBugReportPrepareResponse.ProposalOrBugReportImagePrepareResponse> imagePrepareResponse = new ArrayList<>();
        for (int i = 0; i < proposalOrBugReportImageFileNames.size(); i++) {
            ReportImagePath reportImagePath =
                    ReportImagePath.create(memberId, reportId, proposalOrBugReportImageFileNames.get(i));
            imagePrepareResponse.add(
                    proposalOrBugReportMapper.toProposalOrBugReportImagePrepareResponse(
                            reportImagePath,
                            memberImageIOHelper.issueStorageUrl(reportImagePath, contentTypes.get(i))));
        }
        return proposalOrBugReportMapper.toProposalOrBugReportPrepareResponse(reportId, imagePrepareResponse);
    }

    public void reportProposalOrBug(ProposalOrBugReportRecord_V2 record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        memberValidationHelper.validateIfMemberExists(memberId);

        ReportId reportId = ReportId.generate();
        ReportTitle reportTitle = ReportTitle.create(record.title());
        ReportContent reportContent = ReportContent.create(record.content());
        List<String> fileKeys = record.fileKeys();

        List<ProposalOrBugReportImage> proposalOrBugReportImages;
        if (fileKeys == null) {
            proposalOrBugReportImages = List.of();
        } else {
            proposalOrBugReportImages = fileKeys.stream()
                    .map(fileKey ->
                            ProposalOrBugReportImage.create(
                                    ReportImagePath.create(fileKey), ReportImageBytes.create(null)))
                    .toList();
        }

        reportRepository.reportProposalOrBug(
                memberId,
                ProposalOrBugReport.create(reportId, reportTitle, reportContent, proposalOrBugReportImages));
    }

    public void reportPostAbuse(PostAbuseReportRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectPostId activitySubjectPostId = ActivitySubjectPostId.create(record.postUlid());
        validateBeforeReportPostAbuse(memberId, activitySubjectPostId);

        ReportTime reportTime = reportRepository.reportPostAbuse(memberId, activitySubjectPostId);
        applicationEventPublisher.publishEvent(
                PostAbuseReportEvent.create(activitySubjectPostId.getValue(), reportTime.getValue()));
    }

    public void reportCommentAbuse(CommentAbuseReportRecord record) {
        MemberId memberId = MemberId.fromUuid(record.memberId());
        ActivitySubjectCommentId activitySubjectCommentId = ActivitySubjectCommentId.create(
                ActivitySubjectPostId.create(record.postUlid()), ActivitySubjectCommentPath.create(record.path()));
        validateBeforeReportCommentAbuse(memberId, activitySubjectCommentId);

        ReportTime reportTime = reportRepository.reportCommentAbuse(memberId, activitySubjectCommentId);
        applicationEventPublisher.publishEvent(
                CommentAbuseReportEvent.create(
                        activitySubjectCommentId.getActivitySubjectPostId().getValue(),
                        activitySubjectCommentId.getActivitySubjectCommentPath().getValue(),
                        reportTime.getValue()));
    }

    public void withdraw(MemberWithdrawalRecord record) {
        String accessToken = record.accessToken();
        String authCode = record.authCode();
        String authProvider = record.authProvider();
        MemberId memberId = MemberId.fromUuid(jwtTokenProvider.getMemberUuidFromToken(accessToken, JwtTokenType.ACCESS));
        validateBeforeWithdraw(memberId, authCode, authProvider);

        String socialAccessToken = null;
        if (!StringUtils.isBlank(authCode) && !StringUtils.isBlank(authProvider)) {
            memberSocialTranslator.validateIfSocialAccountDeletable(authProvider, memberId.getValue());
            socialAccessToken = memberSocialTranslator.getSocialAccessToken(authCode, authProvider);
        } else {
            memberSocialTranslator.validateIfSocialAccountAbsent(memberId.getValue());
        }
        memberRepository.withdraw(memberId, record.reason(), MemberWithdrawOpinion.create(record.opinion()));

        if (socialAccessToken != null) {
            applicationEventPublisher.publishEvent(
                    SocialAccessRevokeTask.create(memberId.getValue(), authProvider, socialAccessToken));
        }
        applicationEventPublisher.publishEvent(AccessTokenBlacklistTask.create(accessToken));
    }

    private void validateBeforeOverrideProfile(MemberId memberId, Nickname nickname, MemberProfileImage memberProfileImage) {
        memberValidationHelper.validateIfMemberExists(memberId);
        Optional<Member> emptyOrMember = memberRepository.getByNickname(nickname);
        if (emptyOrMember.isPresent() && !emptyOrMember.orElseThrow().getMemberId().equals(memberId)) {
            throw new ExistsEntityException(KernelErrorCode.EXISTS_NICKNAME, "nickname");
        }
        memberImageIOHelper.validateIfImageExistsInStorage(memberProfileImage.getMemberProfileImagePath());
    }

    private void validateBeforeLikePost(MemberId memberId, ActivitySubjectPostId activitySubjectPostId) {
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectPostId);
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectPostId);
        if (!activitySubjectPostRepository.isPublished(activitySubjectPostId)) {
            throw new NotAccessibleException(
                    NOT_ACCESSIBLE_POST_LIKE, "activitySubjectPostId", activitySubjectPostId.getValue());
        }
    }

    private void validateBeforeUnlikePost(MemberId memberId, ActivitySubjectPostId activitySubjectPostId) {
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectPostId);
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectPostId);
        if (!activitySubjectPostRepository.isPublished(activitySubjectPostId)) {
            throw new NotAccessibleException(
                    NOT_ACCESSIBLE_POST_LIKE, "activitySubjectPostId", activitySubjectPostId.getValue());
        }
    }

    private void validateBeforeChooseComment(MemberId memberId, ActivitySubjectCommentId activitySubjectCommentId) {
        ActivitySubjectPostId activitySubjectPostId = activitySubjectCommentId.getActivitySubjectPostId();
        String commentPath = activitySubjectCommentId.getActivitySubjectCommentPath().getValue();
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectPostId);
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectPostId);
        memberValidationHelper.validateIfActivitySubjectCommentExists(activitySubjectCommentId);
        memberValidationHelper.validateIfMemberWrotePost(memberId, activitySubjectPostId);
        if (!activitySubjectPostRepository.isInQnaPrimaryCategory(activitySubjectPostId)) {
            throw new NotAccessibleException(
                    NOT_ACCESSIBLE_COMMENT_CHOICE, "activitySubjectPostId", activitySubjectPostId.getValue());
        }
        if (!activitySubjectCommentId.getActivitySubjectCommentPath().isRootPath()) {
            throw new NotAccessibleException(NOT_ACCESSIBLE_COMMENT_CHOICE, "activitySubjectCommentPath", commentPath);
        }
        if (activitySubjectCommentRepository.isWrittenByMember(memberId, activitySubjectCommentId)) {
            throw new NotAccessibleException(NOT_ACCESSIBLE_COMMENT_CHOICE, "activitySubjectCommentPath", commentPath);
        }
        if (activitySubjectCommentRepository.isDeleted(activitySubjectCommentId)) {
            throw new NotAccessibleException(NOT_ACCESSIBLE_COMMENT_CHOICE, "activitySubjectCommentPath", commentPath);
        }
        if (activitySubjectCommentRepository.isAuthorWithdrawn(activitySubjectCommentId)) {
            throw new NotAccessibleException(NOT_ACCESSIBLE_COMMENT_CHOICE, "activitySubjectCommentPath", commentPath);
        }
        if (activitySubjectPostCacheRepository.hasChosenCommentWithDifferentPath(activitySubjectCommentId)) {
            throw new ExistsValueException(EXISTS_CHOSEN_COMMENT,
                    "activitySubjectCommentPath", activitySubjectCommentId.getActivitySubjectCommentPath().getValue());
        }
    }

    private void validateBeforeBookmarkOrCancelPostBookmark(MemberId memberId, ActivitySubjectPostId activitySubjectPostId) {
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectPostId);
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectPostId);
        if (!activitySubjectPostRepository.isPublished(activitySubjectPostId)) {
            throw new NotAccessibleException(
                    NOT_ACCESSIBLE_POST_BOOKMARK, "activitySubjectPostId", activitySubjectPostId.getValue());
        }
    }

    private void validateBeforePrepareProposalOrBugReportImage(
            MemberId memberId, List<String> filenames, List<String> contentTypes) {
        memberValidationHelper.validateIfMemberExists(memberId);
        if (filenames.isEmpty()) {
            throw new EmptyValueException(EMPTY_VALUE, "filenames");
        } else if (contentTypes.isEmpty()) {
            throw new EmptyValueException(EMPTY_VALUE, "contentTypes");
        } else if (filenames.size() != contentTypes.size()) {
            throw new InvalidValueException(MISMATCHED_REPORT_IMAGE_SIZE, List.of("filenames", "contentTypes"));
        } else if (filenames.size() > 3) {
            throw new InvalidValueException(PROPOSAL_OR_BUG_REPORT_IMAGE_NUMBER_OUT_OF_RANGE, "filenames");
        }
    }

    private void validateBeforeReportPostAbuse(MemberId memberId, ActivitySubjectPostId activitySubjectPostId) {
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectPostId);
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectPostId);
        if (!activitySubjectPostRepository.isPublished(activitySubjectPostId)) {
            throw new NotAccessibleException(
                    NOT_ACCESSIBLE_POST_REPORT_FOR_ABUSE, "activitySubjectPostId", activitySubjectPostId.getValue());
        } else if (activitySubjectPostRepository.isWrittenByMember(memberId, activitySubjectPostId)) {
            throw new NotAccessibleException(
                    NOT_ACCESSIBLE_POST_REPORT_FOR_ABUSE, "activitySubjectPostId", activitySubjectPostId.getValue());
        } else if (reportRepository.isMemberAbusePost(memberId, activitySubjectPostId)) {
            throw new ExistsEntityException(
                    EXISTS_POST_ABUSE_REPORT, "postAbuseReport");
        }
    }

    private void validateBeforeReportCommentAbuse(MemberId memberId, ActivitySubjectCommentId activitySubjectCommentId) {
        memberValidationHelper.validateIfMemberExists(memberId);
        memberValidationHelper.validateIfActivitySubjectPostExists(activitySubjectCommentId.getActivitySubjectPostId());
        memberValidationHelper.validateIfActivitySubjectPostIsNotDeleted(activitySubjectCommentId.getActivitySubjectPostId());
        memberValidationHelper.validateIfActivitySubjectCommentExists(activitySubjectCommentId);
        if (activitySubjectCommentRepository.isWrittenByMember(memberId, activitySubjectCommentId)) {
            throw new NotAccessibleException(
                    NOT_ACCESSIBLE_COMMENT_REPORT_FOR_ABUSE,
                    "activitySubjectCommentPath", activitySubjectCommentId.getActivitySubjectCommentPath().getValue());
        } else if (reportRepository.isMemberAbuseComment(memberId, activitySubjectCommentId)) {
            throw new ExistsEntityException(EXISTS_COMMENT_ABUSE_REPORT, "commentAbuseReport");
        }
    }

    private void validateBeforeWithdraw(MemberId memberId, String authCode, String authProvider) {
        memberValidationHelper.validateIfMemberExists(memberId);
        if ((authCode != null && authProvider == null) || (authCode == null && authProvider != null)) {
            throw new InvalidValueException(MISMATCHED_AUTH_INFO, List.of("authCode", "authProvider"));
        }
    }
}
