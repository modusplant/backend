package kr.modusplant.domains.comment.adapter.listener;

import kr.modusplant.domains.comment.common.util.domain.event.CommentRegisterRollbackEventTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCacheRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCommandRepository;
import kr.modusplant.domains.post.common.util.domain.event.PostDeleteEventTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.QueryTimeoutException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class CommentEventListenerTest implements CommentRegisterRollbackEventTestUtils, PostDeleteEventTestUtils,
        ParentPostIdTestUtils, CommentPathTestUtils, CommentAuthorIdTestUtils {
    private final CommentCacheRepository cacheRepository = Mockito.mock(CommentCacheRepository.class);
    private final CommentCommandRepository commandRepository = Mockito.mock(CommentCommandRepository.class);
    private final CommentEventListener commentEventListener =
            new CommentEventListener(cacheRepository, commandRepository);

    @Test
    @DisplayName("게시글 삭제 이벤트로 하위 댓글 소프트 삭제 시 활동 수행")
    void testDeleteCommentsOfDeletedPost_givenPostDeleteEvent_willProcessAction() {
        // when
        commentEventListener.deleteCommentsOfDeletedPost(testPostDeleteEvent);

        // then
        verify(commandRepository).deleteCommentsByPost(testParentPostId);
    }

    @Test
    @DisplayName("데이터베이스 실패 상태로 하위 댓글 소프트 삭제 시 활동 수행")
    void testDeleteCommentsOfDeletedPost_givenDatabaseFailure_willProcessAction() {
        // given
        doThrow(new QueryTimeoutException("database down")).when(commandRepository).deleteCommentsByPost(testParentPostId);

        // when & then
        assertDoesNotThrow(() -> commentEventListener.deleteCommentsOfDeletedPost(testPostDeleteEvent));
    }

    @Test
    @DisplayName("게시글 삭제 이벤트로 댓글 캐시 제거 시 활동 수행")
    void testRemoveCommentCachesOfDeletedPost_givenPostDeleteEvent_willProcessAction() {
        // when
        commentEventListener.removeCommentCachesOfDeletedPost(testPostDeleteEvent);

        // then
        verify(cacheRepository).removeAllByPostId(testParentPostId);
    }

    @Test
    @DisplayName("캐시 제거 실패 상태로 삭제된 게시글의 댓글 캐시 제거 시 활동 수행")
    void testRemoveCommentCachesOfDeletedPost_givenCacheFailure_willProcessAction() {
        // given
        doThrow(new RuntimeException()).when(cacheRepository).removeAllByPostId(testParentPostId);

        // when & then
        assertDoesNotThrow(() -> commentEventListener.removeCommentCachesOfDeletedPost(testPostDeleteEvent));
    }

    @Test
    @DisplayName("댓글 등록 롤백 이벤트로 멱등성 마커 제거 시 활동 수행")
    void testRemoveIdempotencyMarker_givenCommentRegisterRollbackEvent_willProcessAction() {
        // when
        commentEventListener.removeIdempotencyMarker(testCommentRegisterRollbackEvent);

        // then
        verify(cacheRepository).removeIdempotencyMarker(testParentPostId, testCommentPath, testCommentAuthorId);
    }

    @Test
    @DisplayName("캐시 제거 실패 상태로 멱등성 마커 제거 시 활동 수행")
    void testRemoveIdempotencyMarker_givenCacheFailure_willProcessAction() {
        // given
        doThrow(new RuntimeException()).when(cacheRepository)
                .removeIdempotencyMarker(testParentPostId, testCommentPath, testCommentAuthorId);

        // when & then
        assertDoesNotThrow(() -> commentEventListener.removeIdempotencyMarker(testCommentRegisterRollbackEvent));
    }
}
