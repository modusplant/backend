package kr.modusplant.domains.comment.adapter.mapper;

import kr.modusplant.domains.comment.usecase.model.CommentOfAuthorReadModel;
import kr.modusplant.domains.comment.usecase.model.CommentOfPostReadModel;
import kr.modusplant.domains.comment.usecase.port.mapper.CommentMapper;
import kr.modusplant.domains.comment.usecase.response.CommentOfPostResponse;
import kr.modusplant.domains.comment.usecase.response.CommentOffsetPageResponse;
import kr.modusplant.shared.library.aws.service.AmazonS3Service;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import static kr.modusplant.shared.constant.DisplayNickname.DELETED_COMMENT_DISPLAY_NICKNAME;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;

@Component
@RequiredArgsConstructor
public class CommentMapperImpl implements CommentMapper {

    private final AmazonS3Service fileService;

    @Override
    public CommentOffsetPageResponse<CommentOfAuthorReadModel> toCommentPageResponseWithOnePlusPage(
            Page<CommentOfAuthorReadModel> paginatedReadModel) {
        return new CommentOffsetPageResponse<>(
                paginatedReadModel.getContent(),
                paginatedReadModel.getNumber() + 1,
                paginatedReadModel.getSize(),
                paginatedReadModel.getTotalElements(),
                paginatedReadModel.getTotalPages(),
                paginatedReadModel.hasNext(),
                paginatedReadModel.hasPrevious());
    }

    @Override
    public CommentOfPostResponse toCommentOfPostResponse(CommentOfPostReadModel readModel) {
        boolean replyToIsExisted = readModel.replyToIsExisted();
        boolean replyToIsDeleted = replyToIsExisted
                ? readModel.replyToIsDeleted()
                : readModel.replyToPath() != null;
        String replyToNickname = null;
        if (replyToIsDeleted) {
            replyToNickname = DELETED_COMMENT_DISPLAY_NICKNAME;
        } else if (replyToIsExisted) {
            replyToNickname = readModel.replyToIsWithdrawn() ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : readModel.replyToNickname();
        }
        return new CommentOfPostResponse(
                readModel.isWithdrawn() || readModel.profileImage() == null ? null : fileService.generateGetPresignedUrl(readModel.profileImage()),
                readModel.isWithdrawn() ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : readModel.nickname(),
                readModel.isWithdrawn(), readModel.path(), readModel.content(), readModel.likeCount(),
                readModel.isLiked(), readModel.createdAt(), readModel.updatedAt(), readModel.isDeleted(),
                readModel.deletionType(), readModel.isChosen(), readModel.replyToPath(), replyToIsExisted, replyToNickname, replyToIsDeleted,
                readModel.replyToDeletionType(), readModel.replyToIsWithdrawn()
        );
    }
}
