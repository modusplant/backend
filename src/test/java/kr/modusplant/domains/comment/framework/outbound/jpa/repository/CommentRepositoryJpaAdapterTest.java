package kr.modusplant.domains.comment.framework.outbound.jpa.repository;

import kr.modusplant.domains.comment.common.util.domain.aggregate.CommentTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.common.util.framework.outbound.jpa.compositekey.CommentCompositeKeyTestUtils;
import kr.modusplant.domains.comment.common.util.framework.outbound.jpa.entity.CommentEntityTestUtils;
import kr.modusplant.domains.comment.common.util.usecase.response.CommentResponseTestUtils;
import kr.modusplant.domains.comment.domain.exception.enums.CommentErrorCode;
import kr.modusplant.domains.comment.domain.vo.CommentContent;
import kr.modusplant.domains.comment.framework.outbound.jpa.entity.CommentEntity;
import kr.modusplant.domains.comment.framework.outbound.jpa.mapper.supers.CommentJpaMapper;
import kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

public class CommentRepositoryJpaAdapterTest implements ParentPostIdTestUtils,
        CommentResponseTestUtils, MemberIdTestUtils,
        CommentAuthorIdTestUtils, CommentTestUtils, CommentPathTestUtils,
        CommentEntityTestUtils, CommentCompositeKeyTestUtils {
    private final MemberJpaRepository memberRepository = Mockito.mock(MemberJpaRepository.class);
    private final CommentJpaRepository commentRepository = Mockito.mock(CommentJpaRepository.class);
    private final PostJpaRepository postRepository = Mockito.mock(PostJpaRepository.class);
    private final CommentJpaMapper mapper = Mockito.mock(CommentJpaMapper.class);
    private final CommentRepositoryJpaAdapter jpaAdapter = new CommentRepositoryJpaAdapter(
            memberRepository, postRepository, commentRepository, mapper);

    @Test
    @DisplayName("유효한 댓글로 댓글 저장")
    public void testSave_givenValidComment_willSaveComment() {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        PostEntity postEntity = Mockito.mock(PostEntity.class);
        CommentEntity commentEntity = createCommentEntityBuilder().build();

        given(memberRepository.findByUuid(testValidComment.getCommentAuthorId().getValue())).willReturn(Optional.of(memberEntity));
        given(postRepository.findByUlid(testValidComment.getParentPostId().getValue())).willReturn(Optional.of(postEntity));
        given(mapper.toCommCommentEntity(testValidComment, memberEntity, postEntity)).willReturn(commentEntity);

        // when
        jpaAdapter.save(testValidComment);

        // then
        verify(commentRepository, times(1)).save(commentEntity);
    }

    @Test
    @DisplayName("존재하지 않는 작성자로 댓글 저장 시 예외 반환")
    public void testSave_givenNonExistentAuthor_willThrowException() {
        // given
        given(memberRepository.findByUuid(testValidComment.getCommentAuthorId().getValue())).willReturn(Optional.empty());

        // when
        InvalidValueException ex = assertThrows(InvalidValueException.class,
                () -> jpaAdapter.save(testValidComment));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_FOUND_COMMENT_AUTHOR);
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 댓글 저장 시 예외 반환")
    public void testSave_givenNonExistentPost_willThrowException() {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        given(memberRepository.findByUuid(testValidComment.getCommentAuthorId().getValue())).willReturn(Optional.of(memberEntity));
        given(postRepository.findByUlid(testValidComment.getParentPostId().getValue())).willReturn(Optional.empty());

        // when
        InvalidValueException ex = assertThrows(InvalidValueException.class,
                () -> jpaAdapter.save(testValidComment));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(CommentErrorCode.NOT_FOUND_PARENT_POST);
    }

    @Test
    @DisplayName("유효한 댓글 id와 내용으로 댓글 갱신")
    public void testUpdateContent_givenValidCommentIdAndContent_willSaveCommentWithNewContent() {
        // given
        CommentEntity beforeUpdate = createCommentEntityBuilder()
                .content("content before updating.")
                .build();
        CommentEntity afterUpdate = createCommentEntityBuilder().build();
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.of(beforeUpdate));
        given(commentRepository.save(afterUpdate)).willReturn(null);

        // when
        jpaAdapter.updateContent(ParentPostIdTestUtils.testParentPostId, testCommentPath, CommentContent.create(afterUpdate.getContent()));

        // then
        verify(commentRepository, times(1)).findById(TEST_COMMENT_ID);
        verify(commentRepository, times(1)).save(afterUpdate);
    }

    @Test
    @DisplayName("무효한 댓글 id와 내용으로 댓글 갱신 시 예외 반환")
    public void testUpdateContent_givenInvalidCommentIdAndContent_willThrowException() {
        // given
        CommentEntity afterUpdate = createCommentEntityBuilder().build();
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.empty());
        given(commentRepository.save(afterUpdate)).willReturn(null);

        // when
        NotFoundEntityException ex = assertThrows(
                NotFoundEntityException.class, () -> jpaAdapter.updateContent(ParentPostIdTestUtils.testParentPostId, testCommentPath, CommentContent.create(afterUpdate.getContent())));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_COMMENT);
        assertThat(ex.getEntityName()).isEqualTo(TableName.COMM_COMMENT);
    }

    @Test
    @DisplayName("존재하는 채택 댓글 id로 삭제 처리 시 markAsDeleted와 markAsNotChosen 후 저장됨")
    public void testDeleteComment_givenExistingChosenComment_willMarkAndSave() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder().isChosen(true).build();
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.of(commentEntity));

        // when
        jpaAdapter.deleteComment(ParentPostIdTestUtils.testParentPostId, testCommentPath);

        // then
        assertThat(commentEntity.getIsDeleted()).isTrue();
        assertThat(commentEntity.getIsDeletedByAuthor()).isNotEqualTo(true);
        assertThat(commentEntity.getIsChosen()).isFalse();
        verify(commentRepository, times(1)).save(commentEntity);
    }

    @Test
    @DisplayName("존재하는 댓글 id로 작성자 삭제 처리 시 markAsDeletedByAuthor 후 저장됨")
    public void testDeleteCommentByAuthor_givenExistingComment_willMarkAndSave() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder().build();
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.of(commentEntity));

        // when
        jpaAdapter.deleteCommentByAuthor(ParentPostIdTestUtils.testParentPostId, testCommentPath);

        // then
        assertThat(commentEntity.getIsDeleted()).isTrue();
        assertThat(commentEntity.getIsDeletedByAuthor()).isTrue();
        verify(commentRepository, times(1)).save(commentEntity);
    }

    @Test
    @DisplayName("존재하지 않는 댓글 id로 작성자 삭제 처리 시 아무 동작도 하지 않음")
    public void testDeleteCommentByAuthor_givenNonExistentComment_willDoNothing() {
        // given
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.empty());

        // when
        jpaAdapter.deleteCommentByAuthor(ParentPostIdTestUtils.testParentPostId, testCommentPath);

        // then
        verify(commentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("존재하는 댓글 id로 복구 처리 시 markAsNotDeleted 후 저장됨")
    public void testRestoreComment_givenExistingComment_willMarkAndSave() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder().isDeleted(true).isDeletedByAuthor(true).build();
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.of(commentEntity));

        // when
        jpaAdapter.restoreComment(ParentPostIdTestUtils.testParentPostId, testCommentPath);

        // then
        assertThat(commentEntity.getIsDeleted()).isFalse();
        assertThat(commentEntity.getIsDeletedByAuthor()).isFalse();
        verify(commentRepository, times(1)).save(commentEntity);
    }

    @Test
    @DisplayName("존재하지 않는 댓글 id로 복구 처리 시 아무 동작도 하지 않음")
    public void testRestoreComment_givenNonExistentComment_willDoNothing() {
        // given
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.empty());

        // when
        jpaAdapter.restoreComment(ParentPostIdTestUtils.testParentPostId, testCommentPath);

        // then
        verify(commentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("존재하지 않는 댓글 id로 삭제 처리 시 아무 동작도 하지 않음")
    public void testDeleteComment_givenNonExistentComment_willDoNothing() {
        // given
        given(commentRepository.findById(TEST_COMMENT_ID)).willReturn(Optional.empty());

        // when
        jpaAdapter.deleteComment(ParentPostIdTestUtils.testParentPostId, testCommentPath);

        // then
        verify(commentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
