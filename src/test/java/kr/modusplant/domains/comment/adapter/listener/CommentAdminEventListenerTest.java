package kr.modusplant.domains.comment.adapter.listener;

import kr.modusplant.domains.comment.adapter.helper.CommentValidationHelper;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCommandRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentQueryRepository;
import kr.modusplant.domains.member.domain.event.CommentAbuseReportApproveEvent;
import kr.modusplant.domains.member.domain.event.CommentAbuseReportDismissEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class CommentAdminEventListenerTest implements ParentPostIdTestUtils, CommentPathTestUtils {
    private final CommentCommandRepository commandRepository = Mockito.mock(CommentCommandRepository.class);
    private final CommentQueryRepository queryRepository = Mockito.mock(CommentQueryRepository.class);
    private final CommentValidationHelper commentValidationHelper = Mockito.mock(CommentValidationHelper.class);
    private final CommentAdminEventListener commentAdminEventListener = new CommentAdminEventListener(
            commandRepository, queryRepository, commentValidationHelper);

    @Test
    @DisplayName("댓글 신고 승인 이벤트로 댓글 삭제 시 활동 수행")
    void testDeleteComment_givenExistingComment_willDeleteComment() {
        // given
        CommentAbuseReportApproveEvent event =
                CommentAbuseReportApproveEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH);

        // when
        commentAdminEventListener.deleteComment(event);

        // then
        verify(commentValidationHelper).validateIfParentPostExists(testParentPostId);
        verify(commentValidationHelper).validateIfParentPostIsPublished(testParentPostId);
        verify(commentValidationHelper).validateIfCommentExists(testParentPostId, testCommentPath);
        verify(commandRepository).deleteComment(testParentPostId, testCommentPath);
    }

    @Test
    @DisplayName("댓글 신고 반려 이벤트로 댓글 복구 시 활동 수행")
    void testRestoreComment_givenCommentNotDeletedByAuthor_willRestoreComment() {
        // given
        CommentAbuseReportDismissEvent event =
                CommentAbuseReportDismissEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH);
        given(queryRepository.isCommentDeletedByAuthor(testParentPostId, testCommentPath)).willReturn(false);

        // when
        commentAdminEventListener.restoreComment(event);

        // then
        verify(commentValidationHelper).validateIfParentPostExists(testParentPostId);
        verify(commentValidationHelper).validateIfParentPostIsPublished(testParentPostId);
        verify(commentValidationHelper).validateIfCommentExists(testParentPostId, testCommentPath);
        verify(commandRepository).restoreComment(testParentPostId, testCommentPath);
    }

    @Test
    @DisplayName("작성자가 삭제한 댓글에 대한 신고 반려 이벤트로 댓글을 복구하지 않음")
    void testRestoreComment_givenCommentDeletedByAuthor_willNotRestoreComment() {
        // given
        CommentAbuseReportDismissEvent event =
                CommentAbuseReportDismissEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH);
        given(queryRepository.isCommentDeletedByAuthor(testParentPostId, testCommentPath)).willReturn(true);

        // when
        commentAdminEventListener.restoreComment(event);

        // then
        verify(commandRepository, never()).restoreComment(any(), any());
    }
}
