package kr.modusplant.domains.comment.adapter.listener;

import kr.modusplant.domains.comment.adapter.helper.CommentValidationHelper;
import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;
import kr.modusplant.domains.comment.usecase.port.repository.CommentAuthorRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCommandRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentQueryRepository;
import kr.modusplant.domains.member.domain.event.CommentAbuseReportApproveEvent;
import kr.modusplant.domains.member.domain.event.CommentAbuseReportDismissEvent;
import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.NotAccessibleException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CommentAdminEventListener {
    private final CommentCommandRepository commandRepository;
    private final CommentQueryRepository queryRepository;
    private final CommentAuthorRepository authorRepository;
    private final CommentValidationHelper commentValidationHelper;

    @EventListener
    public void deleteComment(CommentAbuseReportApproveEvent event) {
        ParentPostId parentPostId = ParentPostId.create(event.getPostUlid());
        CommentPath commentPath = CommentPath.create(event.getPath());
        validateIfAdminCanHandleComment(event.getMemberId(), parentPostId, commentPath);

        commandRepository.deleteComment(parentPostId, commentPath);
    }

    @EventListener
    public void restoreComment(CommentAbuseReportDismissEvent event) {
        ParentPostId parentPostId = ParentPostId.create(event.getPostUlid());
        CommentPath commentPath = CommentPath.create(event.getPath());
        validateIfAdminCanHandleComment(event.getMemberId(), parentPostId, commentPath);

        // 작성자의 삭제는 신고 반려에 우선하므로 복구하지 않음
        if (!queryRepository.isCommentDeletedByAuthor(parentPostId, commentPath)) {
            commandRepository.restoreComment(parentPostId, commentPath);
        }
    }

    private void validateIfAdminCanHandleComment(UUID memberId, ParentPostId parentPostId, CommentPath commentPath) {
        if (authorRepository.getRole(CommentAuthorId.fromUuid(memberId)) != Role.ADMIN) {
            throw new NotAccessibleException(
                    GeneralErrorCode.ADMIN_ROLE_REQUIRED_TO_ACCESS, "memberId", String.valueOf(memberId));
        }
        commentValidationHelper.validateIfParentPostExists(parentPostId);
        commentValidationHelper.validateIfParentPostIsPublished(parentPostId);
        commentValidationHelper.validateIfCommentExists(parentPostId, commentPath);
    }
}
