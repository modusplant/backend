package kr.modusplant.domains.member.framework.outbound;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.PostBookmarkEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.PostLikeEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.PostBookmarkJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.PostLikeJpaRepository;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PrimaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.enums.PostType;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectPostIdTestUtils.testActivitySubjectPostId;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode.NOT_FOUND_POST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class ActivitySubjectPostRepositoryAdapterTest implements PostEntityTestUtils {
    PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    PostLikeJpaRepository postLikeJpaRepository = Mockito.mock(PostLikeJpaRepository.class);
    PostBookmarkJpaRepository postBookmarkJpaRepository = Mockito.mock(PostBookmarkJpaRepository.class);
    ActivitySubjectPostRepositoryAdapter activitySubjectPostIdRepositoryAdapter = new ActivitySubjectPostRepositoryAdapter(postJpaRepository, postLikeJpaRepository, postBookmarkJpaRepository);

    @Test
    @DisplayName("isIdExist로 true 반환")
    void testIsIdExist_givenIdThatExists_willReturnTrue() {
        // given & when
        given(postJpaRepository.existsByUlid(testActivitySubjectPostId.getValue())).willReturn(true);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isIdExist(testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isIdExist로 false 반환")
    void testIsIdExist_givenIdThatIsNotExist_willReturnFalse() {
        // given & when
        given(postJpaRepository.existsByUlid(testActivitySubjectPostId.getValue())).willReturn(false);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isIdExist(testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("isPublished로 true 반환")
    void testIsPublished_givenIdThatIsPublished_willReturnTrue() {
        // given & when
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.of(createPublishedPostEntityBuilder().build()));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isPublished(testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isPublished로 false 반환")
    void testIsPublished_givenIdThatIsNotPublished_willReturnFalse() {
        // given & when
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.of(createPublishedPostEntityBuilder().isPublished(false).build()));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isPublished(testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 isPublished 실행 실패")
    void testIsPublished_givenNotFoundPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> activitySubjectPostIdRepositoryAdapter.isPublished(testActivitySubjectPostId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("isDeleted로 게시글의 삭제 여부 반환")
    void testIsDeleted_givenPost_willReturnBoolean(boolean isDeletedSoftly) {
        // given
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(
                Optional.of(createPublishedPostEntityBuilder().isDeletedSoftly(isDeletedSoftly).build()));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isDeleted(testActivitySubjectPostId)).isEqualTo(isDeletedSoftly);
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 isDeleted 실행 실패")
    void testIsDeleted_givenNotFoundPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class,
                () -> activitySubjectPostIdRepositoryAdapter.isDeleted(testActivitySubjectPostId));

        // then
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);
    }

    @Test
    @DisplayName("isInQnaPrimaryCategory로 true 반환")
    void testIsInQnaPrimaryCategory_givenQnaCategory_willReturnTrue() {
        // given
        PostEntity mockPost = mock(PostEntity.class);
        PrimaryCategoryEntity mockCategory = mock(PrimaryCategoryEntity.class);
        given(mockCategory.getCategory()).willReturn(PostType.QNA.getValue());
        given(mockPost.getPrimaryCategory()).willReturn(mockCategory);
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.of(mockPost));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isInQnaPrimaryCategory(testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isInQnaPrimaryCategory로 false 반환")
    void testIsInQnaPrimaryCategory_givenOtherCategory_willReturnFalse() {
        // given
        PostEntity mockPost = mock(PostEntity.class);
        PrimaryCategoryEntity mockCategory = mock(PrimaryCategoryEntity.class);
        given(mockCategory.getCategory()).willReturn(PostType.TIP.getValue());
        given(mockPost.getPrimaryCategory()).willReturn(mockCategory);
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.of(mockPost));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isInQnaPrimaryCategory(testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("대표 카테고리가 없을 때 isInQnaPrimaryCategory로 false 반환")
    void testIsInQnaPrimaryCategory_givenNullCategory_willReturnFalse() {
        // given
        PostEntity mockPost = mock(PostEntity.class);
        given(mockPost.getPrimaryCategory()).willReturn(null);
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.of(mockPost));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isInQnaPrimaryCategory(testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 isInQnaPrimaryCategory 실행 실패")
    void testIsInQnaPrimaryCategory_givenNotFoundPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> activitySubjectPostIdRepositoryAdapter.isInQnaPrimaryCategory(testActivitySubjectPostId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);
    }

    @Test
    @DisplayName("isWrittenByMember로 true 반환")
    void testIsWrittenByMember_givenPostWrittenByMember_willReturnTrue() {
        // given
        PostEntity mockPost = mock(PostEntity.class);
        MemberEntity mockAuthMember = mock(MemberEntity.class);
        given(mockAuthMember.getUuid()).willReturn(testMemberId.getValue());
        given(mockPost.getAuthMember()).willReturn(mockAuthMember);
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.of(mockPost));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isWrittenByMember(testMemberId, testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isWrittenByMember로 false 반환")
    void testIsWrittenByMember_givenPostWrittenByOtherMember_willReturnFalse() {
        // given
        PostEntity mockPost = mock(PostEntity.class);
        MemberEntity mockAuthMember = mock(MemberEntity.class);
        given(mockAuthMember.getUuid()).willReturn(UUID.randomUUID());
        given(mockPost.getAuthMember()).willReturn(mockAuthMember);
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.of(mockPost));

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isWrittenByMember(testMemberId, testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 isWrittenByMember 실행 실패")
    void testIsWrittenByMember_givenNotFoundPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(testActivitySubjectPostId.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> activitySubjectPostIdRepositoryAdapter.isWrittenByMember(testMemberId, testActivitySubjectPostId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);
    }

    @Test
    @DisplayName("isLiked로 true 반환")
    void testIsLiked_givenIdThatExists_willReturnTrue() {
        // given & when
        given(postLikeJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(true);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isLiked(testMemberId, testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isLiked로 false 반환")
    void testIsLiked_givenIdThatIsNotExist_willReturnFalse() {
        // given & when
        given(postLikeJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(false);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isLiked(testMemberId, testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("isUnliked로 true 반환")
    void testIsUnliked_givenIdThatExists_willReturnTrue() {
        // given & when
        given(postLikeJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(true);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isUnliked(testMemberId, testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("isUnliked로 false 반환")
    void testIsUnliked_givenIdThatIsNotExist_willReturnFalse() {
        // given & when
        given(postLikeJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(false);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isUnliked(testMemberId, testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isBookmarked로 true 반환")
    void testIsBookmarked_givenIdThatExists_willReturnTrue() {
        // given & when
        given(postBookmarkJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(true);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isBookmarked(testMemberId, testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("isLiked로 false 반환")
    void testIsBookmarked_givenIdThatIsNotExist_willReturnFalse() {
        // given & when
        given(postBookmarkJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(false);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isBookmarked(testMemberId, testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("isUnliked로 true 반환")
    void testIsNotBookmarked_givenIdThatExists_willReturnTrue() {
        // given & when
        given(postBookmarkJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(true);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isNotBookmarked(testMemberId, testActivitySubjectPostId)).isEqualTo(false);
    }

    @Test
    @DisplayName("isUnliked로 false 반환")
    void testIsNotBookmarked_givenIdThatIsNotExist_willReturnFalse() {
        // given & when
        given(postBookmarkJpaRepository.existsByPostIdAndMemberId(testActivitySubjectPostId.getValue(), testMemberId.getValue())).willReturn(false);

        // when & then
        assertThat(activitySubjectPostIdRepositoryAdapter.isNotBookmarked(testMemberId, testActivitySubjectPostId)).isEqualTo(true);
    }

    @Test
    @DisplayName("존재하는 게시글에 대해 like 실행 시 좋아요 저장 및 카운트 증가")
    void testLike_givenExistedPost_willIncreaseLikeCount() {
        // given
        PostEntity mockPost = mock(PostEntity.class);
        given(postJpaRepository.findByUlid(any())).willReturn(Optional.of(mockPost));

        // when
        activitySubjectPostIdRepositoryAdapter.like(testMemberId, testActivitySubjectPostId);

        // then
        verify(postLikeJpaRepository, times(1)).save(any(PostLikeEntity.class));
        verify(mockPost, times(1)).increaseLikeCount();
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 like 실행 실패")
    void testLike_givenNotFoundPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> activitySubjectPostIdRepositoryAdapter.like(testMemberId, testActivitySubjectPostId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);

        // then
        verify(postLikeJpaRepository, times(1)).save(any(PostLikeEntity.class));
    }

    @Test
    @DisplayName("존재하는 게시글에 대해 unlike 실행 시 좋아요 삭제 및 카운트 감소")
    void testUnlike_givenExistedPost_willDecreaseLikeCount() {
        // given
        PostEntity mockPost = mock(PostEntity.class);
        given(postJpaRepository.findByUlid(any())).willReturn(Optional.of(mockPost));

        // when
        activitySubjectPostIdRepositoryAdapter.unlike(testMemberId, testActivitySubjectPostId);

        // then
        verify(postLikeJpaRepository, times(1)).delete(any(PostLikeEntity.class));
        verify(mockPost, times(1)).decreaseLikeCount();
    }

    @Test
    @DisplayName("존재하지 않는 게시글로 인해 unlike 실행 실패")
    void testUnlike_givenNotFoundPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(any())).willReturn(Optional.empty());

        // when
        NotFoundEntityException notFoundEntityException = assertThrows(NotFoundEntityException.class, () -> activitySubjectPostIdRepositoryAdapter.unlike(testMemberId, testActivitySubjectPostId));
        assertThat(notFoundEntityException.getErrorCode()).isEqualTo(NOT_FOUND_POST);

        // then
        verify(postLikeJpaRepository, times(1)).delete(any(PostLikeEntity.class));
    }

    @Test
    @DisplayName("bookmark 실행 시 게시글 북마크 정상 저장")
    void testBookmark_givenValidData_willSaveBookmark() {
        // given & when
        activitySubjectPostIdRepositoryAdapter.bookmark(testMemberId, testActivitySubjectPostId);

        // then
        verify(postBookmarkJpaRepository, times(1)).save(any(PostBookmarkEntity.class));
    }

    @Test
    @DisplayName("cancelBookmark 실행 시 게시글 북마크 정상 삭제")
    void testCancelBookmark_givenValidData_willDeleteBookmark() {
        // given & when
        activitySubjectPostIdRepositoryAdapter.cancelBookmark(testMemberId, testActivitySubjectPostId);

        // then
        verify(postBookmarkJpaRepository, times(1)).delete(any(PostBookmarkEntity.class));
    }
}