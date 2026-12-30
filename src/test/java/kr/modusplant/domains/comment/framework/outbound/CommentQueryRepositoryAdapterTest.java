package kr.modusplant.domains.comment.framework.outbound;

import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPageSizeTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentViewerIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.common.util.framework.outbound.jpa.entity.CommentEntityTestUtils;
import kr.modusplant.domains.comment.common.util.usecase.model.CommentOfAuthorPageModelTestUtils;
import kr.modusplant.domains.comment.common.util.usecase.model.CommentOfPostReadModelTestUtils;
import kr.modusplant.domains.comment.framework.outbound.jooq.repository.CommentQueryJooqRepository;
import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.comment.usecase.model.CommentOfAuthorReadModel;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_CREATED_AT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class CommentQueryRepositoryAdapterTest implements CommentAuthorIdTestUtils, CommentPageSizeTestUtils, CommentPathTestUtils, CommentViewerIdTestUtils, ParentPostIdTestUtils, CommentOfAuthorPageModelTestUtils, CommentOfPostReadModelTestUtils, CommentEntityTestUtils {
    private final CommentJpaRepository commentJpaRepository = Mockito.mock(CommentJpaRepository.class);
    private final CommentQueryJooqRepository commentQueryJooqRepository = Mockito.mock(CommentQueryJooqRepository.class);
    private final CommentQueryRepositoryAdapter commentQueryRepositoryAdapter =
            new CommentQueryRepositoryAdapter(commentJpaRepository, commentQueryJooqRepository);

    @Test
    @DisplayName("게시글과 조회자로 List 반환")
    void testFindByPost_givenPostAndViewer_willReturnList() {
        // given
        given(commentQueryJooqRepository.findByPost(testParentPostId.getValue(), testCommentViewerId.getValue()))
                .willReturn(List.of(testCommentOfPostReadModel));

        // when & then
        assertThat(commentQueryRepositoryAdapter.findByPost(testParentPostId, testCommentViewerId)).containsExactly(testCommentOfPostReadModel);
    }

    @Test
    @DisplayName("마지막 댓글 경로로 List 반환")
    void testFindByPost_givenLastPath_willReturnList() {
        // given
        given(commentQueryJooqRepository.findByPost(testParentPostId.getValue(), testCommentPath.getValue(), testCommentPageSize.getValue(), testCommentViewerId.getValue()))
                .willReturn(List.of(testCommentOfPostReadModel));

        // when & then
        assertThat(commentQueryRepositoryAdapter.findByPost(testParentPostId, testCommentPath, testCommentPageSize, testCommentViewerId)).containsExactly(testCommentOfPostReadModel);
    }

    @Test
    @DisplayName("null인 마지막 댓글 경로로 List 반환")
    void testFindByPost_givenNullLastPath_willReturnList() {
        // given
        given(commentQueryJooqRepository.findByPost(testParentPostId.getValue(), null, testCommentPageSize.getValue(), testCommentViewerId.getValue()))
                .willReturn(List.of(testCommentOfPostReadModel));

        // when & then
        assertThat(commentQueryRepositoryAdapter.findByPost(testParentPostId, null, testCommentPageSize, testCommentViewerId)).containsExactly(testCommentOfPostReadModel);
    }

    @Test
    @DisplayName("작성자로 PageImpl 반환")
    void testFindByAuthor_givenAuthor_willReturnPageImpl() {
        // given
        Pageable pageable = PageRequest.of(0, 5);
        PageImpl<CommentOfAuthorReadModel> page = new PageImpl<>(List.of(testCommentOfAuthorReadModel), pageable, 1);
        given(commentQueryJooqRepository.findByAuthor(testCommentAuthorId.getValue(), pageable)).willReturn(page);

        // when & then
        assertThat(commentQueryRepositoryAdapter.findByAuthor(testCommentAuthorId, pageable)).isEqualTo(page);
    }

    @Test
    @DisplayName("게시글로 최신 수정 시각 조회 시 Optional 반환")
    void testFindLatestUpdatedAtByPost_givenPost_willReturnOptional() {
        // given
        given(commentQueryJooqRepository.findLatestUpdatedAtByPost(testParentPostId.getValue()))
                .willReturn(Optional.of(TEST_COMMENT_CREATED_AT));

        // when & then
        assertThat(commentQueryRepositoryAdapter.findLatestUpdatedAtByPost(testParentPostId)).contains(TEST_COMMENT_CREATED_AT);
    }

    @Test
    @DisplayName("작성자로 최신 수정 시각 조회 시 Optional 반환")
    void testFindLatestUpdatedAtByAuthor_givenAuthor_willReturnOptional() {
        // given
        given(commentQueryJooqRepository.findLatestUpdatedAtByAuthor(testCommentAuthorId.getValue()))
                .willReturn(Optional.of(TEST_COMMENT_CREATED_AT));

        // when & then
        assertThat(commentQueryRepositoryAdapter.findLatestUpdatedAtByAuthor(testCommentAuthorId)).contains(TEST_COMMENT_CREATED_AT);
    }

    @Test
    @DisplayName("게시글로 저자의 최신 탈퇴 시각 조회 시 Optional 반환")
    void testFindLatestAuthorWithdrawnAtByPost_givenPost_willReturnOptional() {
        // given
        given(commentQueryJooqRepository.findLatestAuthorWithdrawnAtByPost(testParentPostId.getValue()))
                .willReturn(Optional.of(TEST_COMMENT_CREATED_AT));

        // when & then
        assertThat(commentQueryRepositoryAdapter.findLatestAuthorWithdrawnAtByPost(testParentPostId)).contains(TEST_COMMENT_CREATED_AT);
    }

    @Test
    @DisplayName("댓글 경로로 int 반환")
    void testFindMaximumSiblingPathOrder_givenPath_willReturnInt() {
        // given
        given(commentQueryJooqRepository.findMaximumSiblingPathOrder(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(5);

        // when & then
        assertThat(commentQueryRepositoryAdapter.findMaximumSiblingPathOrder(testParentPostId, testCommentPath)).isEqualTo(5);
    }

    @Test
    @DisplayName("존재하는 댓글의 경로로 true 반환")
    void testIsCommentExists_givenExistingPath_willReturnTrue() {
        // given
        given(commentJpaRepository.existsByPostUlidAndPath(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(true);

        // when & then
        assertThat(commentQueryRepositoryAdapter.isCommentExists(testParentPostId, testCommentPath)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"true, false", "false, true", "true, true"})
    @DisplayName("삭제된 댓글의 경로로 true 반환")
    void testIsCommentDeleted_givenDeletedPath_willReturnTrue(boolean isDeletedSoftly, boolean isDeletedByAbuseReport) {
        // given
        given(commentJpaRepository.findByPostUlidAndPath(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(Optional.of(createCommentEntityBuilder()
                        .isDeletedSoftly(isDeletedSoftly)
                        .isDeletedByAbuseReport(isDeletedByAbuseReport)
                        .build()));

        // when & then
        assertThat(commentQueryRepositoryAdapter.isCommentDeleted(testParentPostId, testCommentPath)).isTrue();
    }

    @Test
    @DisplayName("삭제되지 않은 댓글의 경로로 false 반환")
    void testIsCommentDeleted_givenNotDeletedPath_willReturnFalse() {
        // given
        given(commentJpaRepository.findByPostUlidAndPath(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(Optional.of(createCommentEntityBuilder()
                        .isDeletedSoftly(false)
                        .isDeletedByAbuseReport(false)
                        .build()));

        // when & then
        assertThat(commentQueryRepositoryAdapter.isCommentDeleted(testParentPostId, testCommentPath)).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 댓글의 삭제 여부 확인 시 예외 반환")
    void testIsCommentDeleted_givenNotFoundPath_willThrowException() {
        // given
        given(commentJpaRepository.findByPostUlidAndPath(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(Optional.empty());

        // when
        NotFoundEntityException ex = assertThrows(NotFoundEntityException.class,
                () -> commentQueryRepositoryAdapter.isCommentDeleted(testParentPostId, testCommentPath));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_COMMENT);
    }

    @Test
    @DisplayName("저자가 탈퇴한 댓글의 경로로 true 반환")
    void testIsCommentAuthorWithdrawn_givenPathOfWithdrawnAuthor_willReturnTrue() {
        // given
        given(commentJpaRepository.existsByPostUlidAndPath(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(true);
        given(commentQueryJooqRepository.isCommentAuthorWithdrawn(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(true);

        // when & then
        assertThat(commentQueryRepositoryAdapter.isCommentAuthorWithdrawn(testParentPostId, testCommentPath)).isTrue();
    }

    @Test
    @DisplayName("존재하지 않는 댓글의 저자 탈퇴 여부 확인 시 예외 반환")
    void testIsCommentAuthorWithdrawn_givenNotFoundPath_willThrowException() {
        // given
        given(commentJpaRepository.existsByPostUlidAndPath(testParentPostId.getValue(), testCommentPath.getValue()))
                .willReturn(false);

        // when
        NotFoundEntityException ex = assertThrows(NotFoundEntityException.class,
                () -> commentQueryRepositoryAdapter.isCommentAuthorWithdrawn(testParentPostId, testCommentPath));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_COMMENT);
    }

    @Test
    @DisplayName("댓글을 작성한 저자로 true 반환")
    void testIsCommentWrittenByAuthor_givenWriter_willReturnTrue() {
        // given
        given(commentJpaRepository.existsByPostUlidAndPathAndAuthMemberUuid(testParentPostId.getValue(), testCommentPath.getValue(), testCommentAuthorId.getValue()))
                .willReturn(true);

        // when & then
        assertThat(commentQueryRepositoryAdapter.isCommentWrittenByAuthor(testParentPostId, testCommentPath, testCommentAuthorId)).isTrue();
    }
}
