package kr.modusplant.domains.comment.adapter.listener;

import kr.modusplant.domains.comment.common.util.domain.event.CommentRegisterRollbackEventTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCacheRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class CommentEventListenerTest implements CommentRegisterRollbackEventTestUtils, ParentPostIdTestUtils,
        CommentPathTestUtils, CommentAuthorIdTestUtils {
    private final CommentCacheRepository cacheRepository = Mockito.mock(CommentCacheRepository.class);
    private final CommentEventListener commentEventListener = new CommentEventListener(cacheRepository);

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
