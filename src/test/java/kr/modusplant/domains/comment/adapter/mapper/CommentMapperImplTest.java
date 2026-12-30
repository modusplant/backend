package kr.modusplant.domains.comment.adapter.mapper;

import kr.modusplant.domains.comment.common.util.usecase.model.CommentOfAuthorPageModelTestUtils;
import kr.modusplant.domains.comment.common.util.usecase.model.CommentOfPostReadModelTestUtils;
import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;
import kr.modusplant.domains.comment.usecase.model.CommentOfAuthorReadModel;
import kr.modusplant.domains.comment.usecase.model.CommentOfPostReadModel;
import kr.modusplant.domains.comment.usecase.response.CommentOfPostResponse;
import kr.modusplant.domains.comment.usecase.response.CommentOffsetPageResponse;
import kr.modusplant.shared.library.aws.service.AmazonS3Service;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static kr.modusplant.shared.constant.DisplayNickname.DELETED_COMMENT_DISPLAY_NICKNAME;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

public class CommentMapperImplTest implements
        CommentOfPostReadModelTestUtils, CommentOfAuthorPageModelTestUtils {

    private final AmazonS3Service fileService = Mockito.mock(AmazonS3Service.class);
    private final CommentMapperImpl mapper = new CommentMapperImpl(fileService);

    @Test
    @DisplayName("프로필 이미지가 있는 읽기 모델을 응답으로 변환")
    public void testToCommentOfPostResponse_givenProfileImagePresent_willReturnResponseWithS3Url() {
        // given
        given(fileService.generateGetPresignedUrl(testCommentOfPostReadModel.profileImage())).willReturn("https://s3/profile.png");

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(testCommentOfPostReadModel);

        // then
        assertThat(result.profileImagePath()).isEqualTo("https://s3/profile.png");
        assertThat(result.nickname()).isEqualTo(testCommentOfPostReadModel.nickname());
        assertThat(result.isWithdrawn()).isFalse();
        assertThat(result.path()).isEqualTo(testCommentOfPostReadModel.path());
        assertThat(result.content()).isEqualTo(testCommentOfPostReadModel.content());
        assertThat(result.likeCount()).isEqualTo(testCommentOfPostReadModel.likeCount());
        assertThat(result.isLiked()).isEqualTo(testCommentOfPostReadModel.isLiked());
        assertThat(result.createdAt()).isEqualTo(testCommentOfPostReadModel.createdAt());
        assertThat(result.editedAt()).isEqualTo(testCommentOfPostReadModel.updatedAt());
        assertThat(result.isDeleted()).isEqualTo(testCommentOfPostReadModel.isDeleted());
        assertThat(result.isChosen()).isEqualTo(testCommentOfPostReadModel.isChosen());
        assertThat(result.replyToPath()).isEqualTo(testCommentOfPostReadModel.replyToPath());
        assertThat(result.replyToIsExisted()).isTrue();
        assertThat(result.replyToNickname()).isEqualTo(testCommentOfPostReadModel.replyToNickname());
        assertThat(result.replyToIsDeleted()).isEqualTo(testCommentOfPostReadModel.replyToIsDeleted());
        assertThat(result.replyToIsWithdrawn()).isFalse();
    }

    @Test
    @DisplayName("프로필 이미지가 없는 읽기 모델을 응답으로 변환")
    public void testToCommentOfPostResponse_givenNullProfileImage_willReturnResponseWithNullProfileImagePath() {
        // given
        CommentOfPostReadModel readModel = new CommentOfPostReadModel(
                null, testCommentOfPostReadModel.nickname(), testCommentOfPostReadModel.isWithdrawn(), testCommentOfPostReadModel.path(),
                testCommentOfPostReadModel.content(), testCommentOfPostReadModel.likeCount(),
                testCommentOfPostReadModel.isLiked(), testCommentOfPostReadModel.createdAt(),
                testCommentOfPostReadModel.updatedAt(), testCommentOfPostReadModel.isDeleted(),
                testCommentOfPostReadModel.deletionType(),
                testCommentOfPostReadModel.isChosen(), testCommentOfPostReadModel.replyToPath(), testCommentOfPostReadModel.replyToIsExisted(),
                testCommentOfPostReadModel.replyToNickname(), testCommentOfPostReadModel.replyToIsDeleted(),
                testCommentOfPostReadModel.replyToDeletionType(), testCommentOfPostReadModel.replyToIsWithdrawn());

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.profileImagePath()).isNull();
        then(fileService).should(times(0)).generateGetPresignedUrl(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("삭제된 답글 대상을 가진 읽기 모델을 닉네임이 대체된 답글 대상으로 응답 변환")
    public void testToCommentOfPostResponse_givenDeletedReplyToComment_willReturnResponseWithDeletedReplyToNickname() {
        // given
        CommentOfPostReadModel readModel = createReadModelWithReplyTo(
                testCommentOfPostReadModel.replyToPath(), true, testCommentOfPostReadModel.replyToNickname(), CommentDeletionType.SOFT, false);

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.replyToPath()).isEqualTo(testCommentOfPostReadModel.replyToPath());
        assertThat(result.replyToIsExisted()).isTrue();
        assertThat(result.replyToNickname()).isEqualTo(DELETED_COMMENT_DISPLAY_NICKNAME);
        assertThat(result.replyToIsDeleted()).isTrue();
        assertThat(result.replyToDeletionType()).isEqualTo(CommentDeletionType.SOFT);
    }

    @Test
    @DisplayName("존재하지 않는 답글 대상을 가진 읽기 모델을 삭제된 답글 대상으로 응답 변환")
    public void testToCommentOfPostResponse_givenMissingReplyToComment_willReturnResponseWithDeletedReplyTo() {
        // given
        CommentOfPostReadModel readModel = createReadModelWithReplyTo(
                testCommentOfPostReadModel.replyToPath(), false, null, null, false);

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.replyToPath()).isEqualTo(testCommentOfPostReadModel.replyToPath());
        assertThat(result.replyToIsExisted()).isFalse();
        assertThat(result.replyToNickname()).isEqualTo(DELETED_COMMENT_DISPLAY_NICKNAME);
        assertThat(result.replyToIsDeleted()).isTrue();
        assertThat(result.replyToDeletionType()).isNull();
    }

    @Test
    @DisplayName("답글 대상이 없는 읽기 모델을 응답으로 변환")
    public void testToCommentOfPostResponse_givenNoReplyToPath_willReturnResponseWithoutReplyTo() {
        // given
        CommentOfPostReadModel readModel = createReadModelWithReplyTo(null, false, null, null, false);

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.replyToPath()).isNull();
        assertThat(result.replyToIsExisted()).isFalse();
        assertThat(result.replyToNickname()).isNull();
        assertThat(result.replyToIsDeleted()).isFalse();
    }

    @Test
    @DisplayName("저자가 탈퇴한 답글 대상을 가진 읽기 모델을 닉네임이 대체된 답글 대상으로 응답 변환")
    public void testToCommentOfPostResponse_givenWithdrawnReplyToAuthor_willReturnResponseWithWithdrawnReplyTo() {
        // given
        CommentOfPostReadModel readModel = createReadModelWithReplyTo(
                testCommentOfPostReadModel.replyToPath(), true, null, null, true);

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.isWithdrawn()).isFalse();
        assertThat(result.replyToPath()).isEqualTo(testCommentOfPostReadModel.replyToPath());
        assertThat(result.replyToIsExisted()).isTrue();
        assertThat(result.replyToNickname()).isEqualTo(WITHDRAWN_MEMBER_DISPLAY_NICKNAME);
        assertThat(result.replyToIsDeleted()).isFalse();
        assertThat(result.replyToIsWithdrawn()).isTrue();
    }

    @Test
    @DisplayName("저자가 탈퇴한 삭제된 답글 대상을 가진 읽기 모델을 삭제와 탈퇴가 모두 표시된 응답으로 변환")
    public void testToCommentOfPostResponse_givenDeletedReplyToCommentOfWithdrawnAuthor_willReturnResponseWithBothFlags() {
        // given
        CommentOfPostReadModel readModel = createReadModelWithReplyTo(
                testCommentOfPostReadModel.replyToPath(), true, null, CommentDeletionType.ABUSE_REPORT, true);

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.replyToPath()).isEqualTo(testCommentOfPostReadModel.replyToPath());
        assertThat(result.replyToIsExisted()).isTrue();
        assertThat(result.replyToNickname()).isEqualTo(DELETED_COMMENT_DISPLAY_NICKNAME);
        assertThat(result.replyToIsDeleted()).isTrue();
        assertThat(result.replyToDeletionType()).isEqualTo(CommentDeletionType.ABUSE_REPORT);
        assertThat(result.replyToIsWithdrawn()).isTrue();
    }

    @Test
    @DisplayName("탈퇴한 저자의 읽기 모델을 닉네임이 대체되고 내용이 유지된 응답으로 변환")
    public void testToCommentOfPostResponse_givenWithdrawnAuthor_willReturnResponseWithContent() {
        // given
        CommentOfPostReadModel readModel = new CommentOfPostReadModel(
                testCommentOfPostReadModel.profileImage(), null, true, testCommentOfPostReadModel.path(), testCommentOfPostReadModel.content(),
                testCommentOfPostReadModel.likeCount(), testCommentOfPostReadModel.isLiked(),
                testCommentOfPostReadModel.createdAt(), testCommentOfPostReadModel.updatedAt(),
                false, null, testCommentOfPostReadModel.isChosen(), null, false, null, false, null, false);

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.profileImagePath()).isNull();
        then(fileService).shouldHaveNoInteractions();
        assertThat(result.nickname()).isEqualTo(WITHDRAWN_MEMBER_DISPLAY_NICKNAME);
        assertThat(result.isWithdrawn()).isTrue();
        assertThat(result.content()).isEqualTo(testCommentOfPostReadModel.content());
        assertThat(result.isDeleted()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(CommentDeletionType.class)
    @DisplayName("삭제된 댓글의 읽기 모델을 삭제 유형이 유지된 응답으로 변환")
    public void testToCommentOfPostResponse_givenDeletedComment_willReturnResponseWithDeletionType(
            CommentDeletionType deletionType) {
        // given
        CommentOfPostReadModel readModel = new CommentOfPostReadModel(
                null, testCommentOfPostReadModel.nickname(), false, testCommentOfPostReadModel.path(),
                testCommentOfPostReadModel.content(), testCommentOfPostReadModel.likeCount(),
                testCommentOfPostReadModel.isLiked(), testCommentOfPostReadModel.createdAt(),
                testCommentOfPostReadModel.updatedAt(), true, deletionType, testCommentOfPostReadModel.isChosen(),
                null, false, null, false, null, false);

        // when
        CommentOfPostResponse result = mapper.toCommentOfPostResponse(readModel);

        // then
        assertThat(result.isDeleted()).isTrue();
        assertThat(result.deletionType()).isEqualTo(deletionType);
    }

    @Test
    @DisplayName("페이지네이션 된 읽기 모델을 1-based 페이지 응답으로 변환")
    public void testToCommentPageResponseWithOnePlusPage_givenPaginatedReadModel_willReturnOneIndexedPageResponse() {
        // given
        Pageable pageable = PageRequest.of(0, 1);
        PageImpl<CommentOfAuthorReadModel> page = new PageImpl<>(List.of(testCommentOfAuthorReadModel), pageable, 1L);

        // when
        CommentOffsetPageResponse<CommentOfAuthorReadModel> result = mapper.toCommentPageResponseWithOnePlusPage(page);

        // then
        assertThat(result.commentList()).isEqualTo(List.of(testCommentOfAuthorReadModel));
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(page.getSize());
        assertThat(result.totalElements()).isEqualTo(page.getTotalElements());
        assertThat(result.totalPages()).isEqualTo(page.getTotalPages());
        assertThat(result.hasNext()).isEqualTo(page.hasNext());
        assertThat(result.hasPrevious()).isEqualTo(page.hasPrevious());
    }

    private CommentOfPostReadModel createReadModelWithReplyTo(
            String replyToPath, boolean replyToIsExisted, String replyToNickname, CommentDeletionType replyToDeletionType,
            boolean replyToIsWithdrawn) {
        return new CommentOfPostReadModel(
                testCommentOfPostReadModel.profileImage(), testCommentOfPostReadModel.nickname(),
                testCommentOfPostReadModel.isWithdrawn(), testCommentOfPostReadModel.path(), testCommentOfPostReadModel.content(),
                testCommentOfPostReadModel.likeCount(), testCommentOfPostReadModel.isLiked(),
                testCommentOfPostReadModel.createdAt(), testCommentOfPostReadModel.updatedAt(),
                testCommentOfPostReadModel.isDeleted(), testCommentOfPostReadModel.deletionType(),
                testCommentOfPostReadModel.isChosen(), replyToPath, replyToIsExisted, replyToNickname,
                replyToDeletionType != null, replyToDeletionType, replyToIsWithdrawn);
    }
}
