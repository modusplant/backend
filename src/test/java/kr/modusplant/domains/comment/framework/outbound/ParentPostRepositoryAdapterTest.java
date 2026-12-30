package kr.modusplant.domains.comment.framework.outbound;

import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class ParentPostRepositoryAdapterTest implements ParentPostIdTestUtils, PostEntityTestUtils {
    private final PostJpaRepository postRepository = Mockito.mock(PostJpaRepository.class);
    private final ParentPostRepositoryAdapter parentPostRepositoryAdapter =
            new ParentPostRepositoryAdapter(postRepository);

    @Test
    @DisplayName("존재하는 게시글 여부 확인 시 true 반환")
    void testIsExists_givenExistingPost_willReturnTrue() {
        // given
        given(postRepository.existsByUlid(testParentPostId.getValue())).willReturn(true);

        // when
        boolean result = parentPostRepositoryAdapter.isExists(testParentPostId);

        // then
        assertThat(result).isTrue();
        verify(postRepository).existsByUlid(testParentPostId.getValue());
    }

    @Test
    @DisplayName("존재하지 않는 게시글 여부 확인 시 false 반환")
    void testIsExists_givenNonExistentPost_willReturnFalse() {
        // given
        given(postRepository.existsByUlid(testParentPostId.getValue())).willReturn(false);

        // when
        boolean result = parentPostRepositoryAdapter.isExists(testParentPostId);

        // then
        assertThat(result).isFalse();
        verify(postRepository).existsByUlid(testParentPostId.getValue());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("게시글의 삭제 여부 반환")
    void testIsDeletedSoftly_givenExistingPost_willReturnBoolean(boolean isDeletedSoftly) {
        // given
        given(postRepository.findByUlid(testParentPostId.getValue()))
                .willReturn(Optional.of(createPublishedPostEntityBuilderWithUuid().isDeletedSoftly(isDeletedSoftly).build()));

        // when & then
        assertThat(parentPostRepositoryAdapter.isDeletedSoftly(testParentPostId)).isEqualTo(isDeletedSoftly);
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 삭제 여부 확인 시 예외 반환")
    void testIsDeletedSoftly_givenNonExistentPost_willThrowException() {
        // given
        given(postRepository.findByUlid(testParentPostId.getValue())).willReturn(Optional.empty());

        // when
        NotFoundEntityException ex = assertThrows(NotFoundEntityException.class,
                () -> parentPostRepositoryAdapter.isDeletedSoftly(testParentPostId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_POST);
    }

    @Test
    @DisplayName("발행된 게시글 여부 확인 시 true 반환")
    void testIsPublished_givenPublishedPost_willReturnTrue() {
        // given
        given(postRepository.findByUlid(testParentPostId.getValue()))
                .willReturn(Optional.of(createPublishedPostEntityBuilderWithUuid().build()));

        // when
        boolean result = parentPostRepositoryAdapter.isPublished(testParentPostId);

        // then
        assertThat(result).isTrue();
        verify(postRepository).findByUlid(testParentPostId.getValue());
    }

    @Test
    @DisplayName("발행되지 않은 게시글 여부 확인 시 false 반환")
    void testIsPublished_givenDraftPost_willReturnFalse() {
        // given
        given(postRepository.findByUlid(testParentPostId.getValue()))
                .willReturn(Optional.of(createDraftPostEntityBuilderWithUuid().build()));

        // when
        boolean result = parentPostRepositoryAdapter.isPublished(testParentPostId);

        // then
        assertThat(result).isFalse();
        verify(postRepository).findByUlid(testParentPostId.getValue());
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 발행 여부 확인 시 예외 반환")
    void testIsPublished_givenNonExistentPost_willThrowException() {
        // given
        given(postRepository.findByUlid(testParentPostId.getValue())).willReturn(Optional.empty());

        // when
        NotFoundEntityException ex = assertThrows(NotFoundEntityException.class,
                () -> parentPostRepositoryAdapter.isPublished(testParentPostId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_POST);
    }
}
