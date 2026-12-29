package kr.modusplant.domains.post.adapter.helper;

import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.domains.post.usecase.port.repository.PostRepository;
import kr.modusplant.shared.exception.NotAccessibleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class PostValidationHelperTest implements PostIdTestUtils {
    private final PostRepository postRepository = Mockito.mock(PostRepository.class);
    private final PostValidationHelper helper = new PostValidationHelper(postRepository);

    @Test
    @DisplayName("삭제되지 않은 게시글의 삭제되지 않음 검증 시 활동 수행")
    void testValidateIfPostIsNotDeletedSoftly_givenUndeletedPost_willProcessAction() {
        // given
        given(postRepository.isDeletedSoftly(testPostId)).willReturn(false);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfPostIsNotDeletedSoftly(testPostId));
        verify(postRepository).isDeletedSoftly(testPostId);
    }

    @Test
    @DisplayName("삭제된 게시글의 삭제되지 않음 검증 시 예외 반환")
    void testValidateIfPostIsNotDeletedSoftly_givenDeletedPost_willThrowException() {
        // given
        given(postRepository.isDeletedSoftly(testPostId)).willReturn(true);

        // when
        NotAccessibleException exception = assertThrows(NotAccessibleException.class,
                () -> helper.validateIfPostIsNotDeletedSoftly(testPostId));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
    }
}
