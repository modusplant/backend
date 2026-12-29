package kr.modusplant.domains.comment.adapter.helper;

import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.domain.exception.DeletedReplyToCommentException;
import kr.modusplant.domains.comment.domain.exception.WithdrawnCommentAuthorException;
import kr.modusplant.domains.comment.domain.exception.enums.CommentErrorCode;
import kr.modusplant.domains.comment.usecase.port.repository.CommentAuthorRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentQueryRepository;
import kr.modusplant.domains.comment.usecase.port.repository.ParentPostRepository;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.NotAccessibleException;
import kr.modusplant.shared.exception.NotFoundValueException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

public class CommentValidationHelperTest implements ParentPostIdTestUtils, CommentPathTestUtils, CommentAuthorIdTestUtils {
    private final CommentQueryRepository queryRepository = Mockito.mock(CommentQueryRepository.class);
    private final CommentAuthorRepository authorRepository = Mockito.mock(CommentAuthorRepository.class);
    private final ParentPostRepository parentPostRepository = Mockito.mock(ParentPostRepository.class);
    private final CommentValidationHelper helper = new CommentValidationHelper(
            queryRepository, authorRepository, parentPostRepository);

    @Test
    @DisplayName("존재하는 작성자 검증 시 활동 수행")
    void testValidateIfAuthorExists_givenExistingAuthor_willProcessAction() {
        // given
        given(authorRepository.isExists(testCommentAuthorId)).willReturn(true);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfAuthorExists(testCommentAuthorId));
        then(authorRepository).should(times(1)).isExists(testCommentAuthorId);
    }

    @Test
    @DisplayName("존재하지 않는 작성자 검증 시 예외 반환")
    void testValidateIfAuthorExists_givenNonExistentAuthor_willThrowException() {
        // given
        given(authorRepository.isExists(testCommentAuthorId)).willReturn(false);

        // when
        NotFoundValueException ex = assertThrows(NotFoundValueException.class,
                () -> helper.validateIfAuthorExists(testCommentAuthorId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_FOUND_COMMENT_AUTHOR);
    }

    @Test
    @DisplayName("삭제되지 않은 게시글 검증 시 활동 수행")
    void testValidateIfParentPostIsNotDeleted_givenUndeletedPost_willProcessAction() {
        // given
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(false);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfParentPostIsNotDeleted(testParentPostId));
        then(parentPostRepository).should(times(1)).isDeletedSoftly(testParentPostId);
    }

    @Test
    @DisplayName("삭제된 게시글의 삭제되지 않음 검증 시 예외 반환")
    void testValidateIfParentPostIsNotDeleted_givenDeletedPost_willThrowException() {
        // given
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(true);

        // when
        NotAccessibleException ex = assertThrows(NotAccessibleException.class,
                () -> helper.validateIfParentPostIsNotDeleted(testParentPostId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
    }

    @Test
    @DisplayName("삭제된 게시글의 존재 검증 시 활동 수행")
    void testValidateIfParentPostExists_givenDeletedPost_willProcessAction() {
        // given
        given(parentPostRepository.isExists(testParentPostId)).willReturn(true);
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(true);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfParentPostExists(testParentPostId));
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 존재 검증 시 예외 반환")
    void testValidateIfParentPostExists_givenNonExistentPost_willThrowException() {
        // given
        given(parentPostRepository.isExists(testParentPostId)).willReturn(false);

        // when
        NotFoundValueException ex = assertThrows(NotFoundValueException.class,
                () -> helper.validateIfParentPostExists(testParentPostId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_FOUND_PARENT_POST);
    }

    @Test
    @DisplayName("게시된 게시글 검증 시 활동 수행")
    void testValidateIfParentPostIsPublished_givenPublishedPost_willProcessAction() {
        // given
        given(parentPostRepository.isPublished(testParentPostId)).willReturn(true);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfParentPostIsPublished(testParentPostId));
        then(parentPostRepository).should(times(1)).isPublished(testParentPostId);
    }

    @Test
    @DisplayName("게시되지 않은 게시글 검증 시 예외 반환")
    void testValidateIfParentPostIsPublished_givenUnpublishedPost_willThrowException() {
        // given
        given(parentPostRepository.isPublished(testParentPostId)).willReturn(false);

        // when
        InvalidValueException ex = assertThrows(InvalidValueException.class,
                () -> helper.validateIfParentPostIsPublished(testParentPostId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_PUBLISHED_POST);
    }

    @Test
    @DisplayName("존재하는 댓글 검증 시 활동 수행")
    void testValidateIfCommentExists_givenExistingComment_willProcessAction() {
        // given
        given(queryRepository.isCommentExists(testParentPostId, testCommentPath)).willReturn(true);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfCommentExists(testParentPostId, testCommentPath));
        then(queryRepository).should(times(1)).isCommentExists(testParentPostId, testCommentPath);
    }

    @Test
    @DisplayName("존재하지 않는 댓글 검증 시 예외 반환")
    void testValidateIfCommentExists_givenNonExistentComment_willThrowException() {
        // given
        given(queryRepository.isCommentExists(testParentPostId, testCommentPath)).willReturn(false);

        // when
        NotFoundValueException ex = assertThrows(NotFoundValueException.class,
                () -> helper.validateIfCommentExists(testParentPostId, testCommentPath));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_COMMENT);
    }

    @Test
    @DisplayName("삭제되지 않은 댓글 검증 시 활동 수행")
    void testValidateIfCommentIsNotDeleted_givenNotDeletedComment_willProcessAction() {
        // given
        given(queryRepository.isCommentDeleted(testParentPostId, testCommentPath)).willReturn(false);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfCommentIsNotDeleted(testParentPostId, testCommentPath));
        then(queryRepository).should(times(1)).isCommentDeleted(testParentPostId, testCommentPath);
    }

    @Test
    @DisplayName("삭제된 댓글 검증 시 예외 반환")
    void testValidateIfCommentIsNotDeleted_givenDeletedComment_willThrowException() {
        // given
        given(queryRepository.isCommentDeleted(testParentPostId, testCommentPath)).willReturn(true);

        // when
        DeletedReplyToCommentException ex = assertThrows(DeletedReplyToCommentException.class,
                () -> helper.validateIfCommentIsNotDeleted(testParentPostId, testCommentPath));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.DELETED_REPLY_TO_COMMENT);
    }

    @Test
    @DisplayName("탈퇴하지 않은 댓글 저자 검증 시 활동 수행")
    void testValidateIfCommentAuthorIsNotWithdrawn_givenNotWithdrawnAuthor_willProcessAction() {
        // given
        given(queryRepository.isCommentAuthorWithdrawn(testParentPostId, testCommentPath)).willReturn(false);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfCommentAuthorIsNotWithdrawn(testParentPostId, testCommentPath));
        then(queryRepository).should(times(1)).isCommentAuthorWithdrawn(testParentPostId, testCommentPath);
    }

    @Test
    @DisplayName("탈퇴한 댓글 저자 검증 시 예외 반환")
    void testValidateIfCommentAuthorIsNotWithdrawn_givenWithdrawnAuthor_willThrowException() {
        // given
        given(queryRepository.isCommentAuthorWithdrawn(testParentPostId, testCommentPath)).willReturn(true);

        // when
        WithdrawnCommentAuthorException ex = assertThrows(WithdrawnCommentAuthorException.class,
                () -> helper.validateIfCommentAuthorIsNotWithdrawn(testParentPostId, testCommentPath));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.WITHDRAWN_COMMENT_AUTHOR);
    }

    @Test
    @DisplayName("작성자 본인이 작성한 댓글 검증 시 활동 수행")
    void testValidateIfCommentWrittenByAuthor_givenCommentWrittenByAuthor_willProcessAction() {
        // given
        given(queryRepository.isCommentWrittenByAuthor(
                testParentPostId, testCommentPath, testCommentAuthorId)).willReturn(true);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfCommentWrittenByAuthor(testParentPostId, testCommentPath, testCommentAuthorId));
        then(queryRepository).should(times(1)).isCommentWrittenByAuthor(
                testParentPostId, testCommentPath, testCommentAuthorId);
    }

    @Test
    @DisplayName("작성자 본인이 작성하지 않은 댓글 검증 시 예외 반환")
    void testValidateIfCommentWrittenByAuthor_givenCommentNotWrittenByAuthor_willThrowException() {
        // given
        given(queryRepository.isCommentWrittenByAuthor(
                testParentPostId, testCommentPath, testCommentAuthorId)).willReturn(false);

        // when
        NotAccessibleException ex = assertThrows(NotAccessibleException.class,
                () -> helper.validateIfCommentWrittenByAuthor(testParentPostId, testCommentPath, testCommentAuthorId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_WRITTEN_COMMENT_BY_AUTHOR);
    }

    @Test
    @DisplayName("작성자가 게시글에 댓글을 쓸 수 있는 모든 조건 충족 시 활동 수행")
    void testValidateIfAuthorCanWriteWithinPost_givenAllConditionsMet_willProcessAction() {
        // given
        given(authorRepository.isExists(testCommentAuthorId)).willReturn(true);
        given(parentPostRepository.isExists(testParentPostId)).willReturn(true);
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(false);
        given(parentPostRepository.isPublished(testParentPostId)).willReturn(true);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfAuthorCanWriteWithinPost(testParentPostId, testCommentAuthorId));
        then(authorRepository).should(times(1)).isExists(testCommentAuthorId);
        then(parentPostRepository).should(times(1)).isExists(testParentPostId);
        then(parentPostRepository).should(times(1)).isDeletedSoftly(testParentPostId);
        then(parentPostRepository).should(times(1)).isPublished(testParentPostId);
    }

    @Test
    @DisplayName("작성자가 게시글에 댓글을 쓸 때 게시글이 게시되지 않았으면 예외 반환")
    void testValidateIfAuthorCanWriteWithinPost_givenUnpublishedPost_willThrowException() {
        // given
        given(authorRepository.isExists(testCommentAuthorId)).willReturn(true);
        given(parentPostRepository.isExists(testParentPostId)).willReturn(true);
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(false);
        given(parentPostRepository.isPublished(testParentPostId)).willReturn(false);

        // when
        InvalidValueException ex = assertThrows(InvalidValueException.class,
                () -> helper.validateIfAuthorCanWriteWithinPost(testParentPostId, testCommentAuthorId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_PUBLISHED_POST);
    }

    @Test
    @DisplayName("작성자가 기존 댓글을 수정/삭제할 수 있는 모든 조건 충족 시 활동 수행")
    void testValidateIfAuthorCanWriteCommentWithinPost_givenAllConditionsMet_willProcessAction() {
        // given
        given(authorRepository.isExists(testCommentAuthorId)).willReturn(true);
        given(parentPostRepository.isExists(testParentPostId)).willReturn(true);
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(false);
        given(parentPostRepository.isPublished(testParentPostId)).willReturn(true);
        given(queryRepository.isCommentExists(testParentPostId, testCommentPath)).willReturn(true);
        given(queryRepository.isCommentWrittenByAuthor(
                testParentPostId, testCommentPath, testCommentAuthorId)).willReturn(true);

        // when & then
        assertDoesNotThrow(() -> helper.validateIfAuthorCanWriteCommentWithinPost(testParentPostId, testCommentPath, testCommentAuthorId));
        then(queryRepository).should(times(1)).isCommentExists(testParentPostId, testCommentPath);
        then(queryRepository).should(times(1)).isCommentWrittenByAuthor(
                testParentPostId, testCommentPath, testCommentAuthorId);
    }

    @Test
    @DisplayName("작성자가 삭제된 게시글의 댓글을 수정/삭제할 때 예외 반환")
    void testValidateIfAuthorCanWriteCommentWithinPost_givenDeletedPost_willThrowException() {
        // given
        given(authorRepository.isExists(testCommentAuthorId)).willReturn(true);
        given(parentPostRepository.isExists(testParentPostId)).willReturn(true);
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(true);

        // when
        NotAccessibleException ex = assertThrows(NotAccessibleException.class,
                () -> helper.validateIfAuthorCanWriteCommentWithinPost(testParentPostId, testCommentPath, testCommentAuthorId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        then(queryRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("작성자가 기존 댓글을 수정/삭제할 때 본인이 작성한 댓글이 아니면 예외 반환")
    void testValidateIfAuthorCanWriteCommentWithinPost_givenCommentNotWrittenByAuthor_willThrowException() {
        // given
        given(authorRepository.isExists(testCommentAuthorId)).willReturn(true);
        given(parentPostRepository.isExists(testParentPostId)).willReturn(true);
        given(parentPostRepository.isDeletedSoftly(testParentPostId)).willReturn(false);
        given(parentPostRepository.isPublished(testParentPostId)).willReturn(true);
        given(queryRepository.isCommentExists(testParentPostId, testCommentPath)).willReturn(true);
        given(queryRepository.isCommentWrittenByAuthor(
                testParentPostId, testCommentPath, testCommentAuthorId)).willReturn(false);

        // when
        NotAccessibleException ex = assertThrows(NotAccessibleException.class,
                () -> helper.validateIfAuthorCanWriteCommentWithinPost(testParentPostId, testCommentPath, testCommentAuthorId));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_WRITTEN_COMMENT_BY_AUTHOR);
    }
}
