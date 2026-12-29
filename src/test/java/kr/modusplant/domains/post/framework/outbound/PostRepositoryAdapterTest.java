package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberEntityTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.*;
import kr.modusplant.domains.post.common.util.domain.aggregate.PostTestUtils;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PrimaryCategoryEntityTestUtils;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.SecondaryCategoryEntityTestUtils;
import kr.modusplant.domains.post.common.util.usecase.model.PostReadModelTestUtils;
import kr.modusplant.domains.post.domain.aggregate.Post;
import kr.modusplant.domains.post.domain.exception.PostNotFoundException;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PrimaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.SecondaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.mapper.supers.PostJpaMapper;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PrimaryCategoryJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.SecondaryCategoryJpaRepository;
import kr.modusplant.domains.post.framework.outbound.redis.PostRecentlyViewRedisRepository;
import kr.modusplant.domains.post.framework.outbound.redis.PostViewCountRedisRepository;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.PostAutoAbuseReportJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class PostRepositoryAdapterTest implements PostTestUtils, PostEntityTestUtils, MemberEntityTestUtils, PrimaryCategoryEntityTestUtils, SecondaryCategoryEntityTestUtils, PostReadModelTestUtils {
    private final PostJpaMapper postJpaMapper = Mockito.mock(PostJpaMapper.class);
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final MemberJpaRepository authorJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final PrimaryCategoryJpaRepository primaryCategoryJpaRepository = Mockito.mock(PrimaryCategoryJpaRepository.class);
    private final SecondaryCategoryJpaRepository secondaryCategoryJpaRepository = Mockito.mock(SecondaryCategoryJpaRepository.class);
    private final PostViewCountRedisRepository postViewCountRedisRepository = Mockito.mock(PostViewCountRedisRepository.class);
    private final PostLikeJpaRepository postLikeJpaRepository = Mockito.mock(PostLikeJpaRepository.class);
    private final PostBookmarkJpaRepository postBookmarkJpaRepository = Mockito.mock(PostBookmarkJpaRepository.class);
    private final PostAbuseReportJpaRepository postAbuseReportJpaRepository = Mockito.mock(PostAbuseReportJpaRepository.class);
    private final PostAbuseReportDashboardJpaRepository postAbuseReportDashboardJpaRepository = Mockito.mock(PostAbuseReportDashboardJpaRepository.class);
    private final PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository = Mockito.mock(PostAutoAbuseReportJpaRepository.class);
    private final PostRecentlyViewRedisRepository postRecentlyViewRedisRepository = Mockito.mock(PostRecentlyViewRedisRepository.class);
    private final PostRepositoryAdapter postRepositoryAdapter = new PostRepositoryAdapter(
            postJpaMapper, postJpaRepository, authorJpaRepository, primaryCategoryJpaRepository, secondaryCategoryJpaRepository, postViewCountRedisRepository,postLikeJpaRepository,postBookmarkJpaRepository,postAbuseReportJpaRepository,postAbuseReportDashboardJpaRepository,postAutoAbuseReportJpaRepository,postRecentlyViewRedisRepository
    );

    @Test
    @DisplayName("게시글 저장하기")
    void testSave_givenPost_willSavePublishedPost() {
        // given
        Post post = createPublishedPost();
        PostEntity postEntity = createPublishedPostEntityBuilderWithUuid().build();
        MemberEntity memberEntity = MemberEntity.builder().uuid(post.getPostAuthorId().getValue()).build();
        PrimaryCategoryEntity primaryCategoryEntity = PrimaryCategoryEntity.builder().id(post.getPrimaryCategoryId().getValue()).build();
        SecondaryCategoryEntity secondaryCategoryEntity = createSecondaryCategoryEntityBuilder()
                .id(post.getSecondaryCategoryId().getValue())
                .primaryCategory(primaryCategoryEntity)
                .build();
        long viewCount = 0L;

        given(authorJpaRepository.findByUuid(post.getPostAuthorId().getValue())).willReturn(Optional.of(memberEntity));
        given(primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue())).willReturn(Optional.of(primaryCategoryEntity));
        given(secondaryCategoryJpaRepository.findById(post.getSecondaryCategoryId().getValue())).willReturn(Optional.of(secondaryCategoryEntity));
        given(postJpaMapper.toPostEntity(post, memberEntity, primaryCategoryEntity, secondaryCategoryEntity, viewCount)).willReturn(postEntity);
        given(postJpaRepository.save(postEntity)).willReturn(postEntity);

        // when
        PostId result = postRepositoryAdapter.save(post);

        // then
        assertThat(result.getValue()).isEqualTo(postEntity.getUlid());
        verify(authorJpaRepository, times(1)).findByUuid(any(UUID.class));
        verify(primaryCategoryJpaRepository).findById(post.getPrimaryCategoryId().getValue());
        verify(secondaryCategoryJpaRepository).findById(post.getSecondaryCategoryId().getValue());
        verify(postJpaMapper).toPostEntity(post, memberEntity, primaryCategoryEntity, secondaryCategoryEntity, viewCount);
        verify(postJpaRepository).save(postEntity);
    }

    @Test
    @DisplayName("모든 입력값이 존재할 때 게시글 임시저장하기")
    void testSave_givenPost_willSaveDraftPost() {
        // given
        Post post = createDraftPost();
        PostEntity postEntity = createPublishedPostEntityBuilderWithUuid().build();
        MemberEntity memberEntity = MemberEntity.builder().uuid(post.getPostAuthorId().getValue()).build();
        PrimaryCategoryEntity primaryCategoryEntity = PrimaryCategoryEntity.builder().id(post.getPrimaryCategoryId().getValue()).build();
        SecondaryCategoryEntity secondaryCategoryEntity = createSecondaryCategoryEntityBuilder()
                .id(post.getSecondaryCategoryId().getValue())
                .primaryCategory(primaryCategoryEntity)
                .build();
        long viewCount = 0L;

        given(authorJpaRepository.findByUuid(post.getPostAuthorId().getValue())).willReturn(Optional.of(memberEntity));
        given(primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue())).willReturn(Optional.of(primaryCategoryEntity));
        given(secondaryCategoryJpaRepository.findById(post.getSecondaryCategoryId().getValue())).willReturn(Optional.of(secondaryCategoryEntity));
        given(postJpaMapper.toPostEntity(post, memberEntity, primaryCategoryEntity, secondaryCategoryEntity, viewCount)).willReturn(postEntity);
        given(postJpaRepository.save(postEntity)).willReturn(postEntity);

        // when
        PostId result = postRepositoryAdapter.save(post);

        // then
        assertThat(result.getValue()).isEqualTo(postEntity.getUlid());
        verify(authorJpaRepository, times(1)).findByUuid(any(UUID.class));
        verify(primaryCategoryJpaRepository).findById(post.getPrimaryCategoryId().getValue());
        verify(secondaryCategoryJpaRepository).findById(post.getSecondaryCategoryId().getValue());
        verify(postJpaMapper).toPostEntity(post, memberEntity, primaryCategoryEntity, secondaryCategoryEntity, viewCount);
        verify(postJpaRepository).save(postEntity);
    }

    @Test
    @DisplayName("null 입력값이 있을 때 게시글 임시저장하기")
    void testSave_givenPostWithNullValue_willSaveDraftPost() {
        // given
        Post post = createDraftPostWithEmptyValue();
        PostEntity postEntity = createDraftPostEntityBuilderWithoutContentWithUuid().build();
        MemberEntity memberEntity = MemberEntity.builder().uuid(post.getPostAuthorId().getValue()).build();
        PrimaryCategoryEntity primaryCategoryEntity = PrimaryCategoryEntity.builder().id(post.getPrimaryCategoryId().getValue()).build();
        long viewCount = 0L;

        given(authorJpaRepository.findByUuid(post.getPostAuthorId().getValue())).willReturn(Optional.of(memberEntity));
        given(primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue())).willReturn(Optional.of(primaryCategoryEntity));
        given(postJpaMapper.toPostEntity(post, memberEntity, primaryCategoryEntity, null, viewCount)).willReturn(postEntity);
        given(postJpaRepository.save(postEntity)).willReturn(postEntity);

        // when
        PostId result = postRepositoryAdapter.save(post);

        // then
        assertThat(result.getValue()).isEqualTo(postEntity.getUlid());
        verify(authorJpaRepository, times(1)).findByUuid(any(UUID.class));
        verify(primaryCategoryJpaRepository).findById(post.getPrimaryCategoryId().getValue());
        verify(secondaryCategoryJpaRepository,never()).findById(any(Integer.class));
        verify(postJpaMapper).toPostEntity(post, memberEntity, primaryCategoryEntity, null, viewCount);
        verify(postJpaRepository).save(postEntity);
    }

    @Test
    @DisplayName("게시글 수정하기 - 발행 게시글")
    void testUpdate_givenPost_willSavePublishedPost() {
        // given
        Post post = createPublishedPost();
        PostEntity postEntity = createPublishedPostEntityBuilderWithUuid().publishedAt(LocalDateTime.now()).build();
        PrimaryCategoryEntity primaryCategoryEntity = PrimaryCategoryEntity.builder().id(post.getPrimaryCategoryId().getValue()).build();
        SecondaryCategoryEntity secondaryCategoryEntity = createSecondaryCategoryEntityBuilder()
                .id(post.getSecondaryCategoryId().getValue())
                .primaryCategory(primaryCategoryEntity)
                .build();
        long viewCount = 0L;

        given(postJpaRepository.findByUlid(post.getPostId().getValue())).willReturn(Optional.of(postEntity));
        given(primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue())).willReturn(Optional.of(primaryCategoryEntity));
        given(secondaryCategoryJpaRepository.findById(post.getSecondaryCategoryId().getValue())).willReturn(Optional.of(secondaryCategoryEntity));
        given(postViewCountRedisRepository.read(post.getPostId())).willReturn(viewCount);
        given(postJpaRepository.save(postEntity)).willReturn(postEntity);

        // when
        postRepositoryAdapter.update(post);

        // then
        verify(postJpaRepository).findByUlid(post.getPostId().getValue());
        verify(primaryCategoryJpaRepository).findById(post.getPrimaryCategoryId().getValue());
        verify(secondaryCategoryJpaRepository).findById(post.getSecondaryCategoryId().getValue());
        verify(postViewCountRedisRepository).read(any(PostId.class));
        verify(postJpaRepository).save(postEntity);
    }

    @Test
    @DisplayName("Redis 조회수가 DB 조회수보다 작을 때 DB 조회수를 유지하여 게시글 수정하기")
    void testUpdate_givenRedisViewCountLowerThanDatabase_willSavePublishedPost() {
        // given
        Post post = createPublishedPost();
        PostEntity postEntity = createPublishedPostEntityBuilderWithUuid().publishedAt(LocalDateTime.now()).viewCount(100L).build();
        PrimaryCategoryEntity primaryCategoryEntity = PrimaryCategoryEntity.builder().id(post.getPrimaryCategoryId().getValue()).build();
        SecondaryCategoryEntity secondaryCategoryEntity = createSecondaryCategoryEntityBuilder()
                .id(post.getSecondaryCategoryId().getValue())
                .primaryCategory(primaryCategoryEntity)
                .build();

        given(postJpaRepository.findByUlid(post.getPostId().getValue())).willReturn(Optional.of(postEntity));
        given(primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue())).willReturn(Optional.of(primaryCategoryEntity));
        given(secondaryCategoryJpaRepository.findById(post.getSecondaryCategoryId().getValue())).willReturn(Optional.of(secondaryCategoryEntity));
        given(postViewCountRedisRepository.read(post.getPostId())).willReturn(1L);
        given(postJpaRepository.save(postEntity)).willReturn(postEntity);

        // when
        postRepositoryAdapter.update(post);

        // then
        assertThat(postEntity.getViewCount()).isEqualTo(100L);
        verify(postJpaRepository).save(postEntity);
    }

    @Test
    @DisplayName("Redis 조회수가 DB 조회수보다 클 때 Redis 조회수로 게시글 수정하기")
    void testUpdate_givenRedisViewCountHigherThanDatabase_willSavePublishedPost() {
        // given
        Post post = createPublishedPost();
        PostEntity postEntity = createPublishedPostEntityBuilderWithUuid().publishedAt(LocalDateTime.now()).viewCount(100L).build();
        PrimaryCategoryEntity primaryCategoryEntity = PrimaryCategoryEntity.builder().id(post.getPrimaryCategoryId().getValue()).build();
        SecondaryCategoryEntity secondaryCategoryEntity = createSecondaryCategoryEntityBuilder()
                .id(post.getSecondaryCategoryId().getValue())
                .primaryCategory(primaryCategoryEntity)
                .build();

        given(postJpaRepository.findByUlid(post.getPostId().getValue())).willReturn(Optional.of(postEntity));
        given(primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue())).willReturn(Optional.of(primaryCategoryEntity));
        given(secondaryCategoryJpaRepository.findById(post.getSecondaryCategoryId().getValue())).willReturn(Optional.of(secondaryCategoryEntity));
        given(postViewCountRedisRepository.read(post.getPostId())).willReturn(150L);
        given(postJpaRepository.save(postEntity)).willReturn(postEntity);

        // when
        postRepositoryAdapter.update(post);

        // then
        assertThat(postEntity.getViewCount()).isEqualTo(150L);
        verify(postJpaRepository).save(postEntity);
    }

    @Test
    @DisplayName("게시글 수정하기 - 임시저장 게시글")
    void testUpdate_givenPost_willReturnPostDetailReadModel() {
        // given
        Post post = createDraftPostWithEmptyValue();
        PostEntity postEntity = createDraftPostEntityBuilderWithoutContentWithUuid().build();
        PrimaryCategoryEntity primaryCategoryEntity = PrimaryCategoryEntity.builder().id(post.getPrimaryCategoryId().getValue()).build();
        long viewCount = 0L;

        given(postJpaRepository.findByUlid(post.getPostId().getValue())).willReturn(Optional.of(postEntity));
        given(primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue())).willReturn(Optional.of(primaryCategoryEntity));
        given(postViewCountRedisRepository.read(post.getPostId())).willReturn(viewCount);
        given(postJpaRepository.save(postEntity)).willReturn(postEntity);

        // when
        postRepositoryAdapter.update(post);

        // then
        verify(postJpaRepository).findByUlid(post.getPostId().getValue());
        verify(primaryCategoryJpaRepository).findById(post.getPrimaryCategoryId().getValue());
        verify(secondaryCategoryJpaRepository,never()).findById(any(Integer.class));
        verify(postViewCountRedisRepository).read(any(PostId.class));
        verify(postJpaRepository).save(postEntity);
    }


    @Test
    @DisplayName("게시글 삭제하기")
    void testDelete_givenPost_willDeletePost() {
        // given
        Post post = createPublishedPost();

        // when
        postRepositoryAdapter.delete(post);

        // then
        verify(postJpaRepository).deleteByUlid(testPostId.getValue());
    }

    @ParameterizedTest
    @CsvSource({"150, 150", "1, 100", ", 100"})
    @DisplayName("더 큰 조회수를 남기고 게시글을 소프트 삭제하는 활동 수행")
    void testDeleteSoftly_givenPostId_willProcessAction(Long cachedViewCount, Long expectedViewCount) {
        // given
        PostEntity postEntity = createPublishedPostEntityBuilderWithUuid().viewCount(100L).build();
        given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));
        given(postViewCountRedisRepository.read(testPostId)).willReturn(cachedViewCount);

        // when
        postRepositoryAdapter.deleteSoftly(testPostId);

        // then
        assertThat(postEntity.getIsDeletedSoftly()).isTrue();
        assertThat(postEntity.getViewCount()).isEqualTo(expectedViewCount);
        verify(postJpaRepository).save(postEntity);
        verify(postJpaRepository, never()).deleteByUlid(any());
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 소프트 삭제 시 예외 반환")
    void testDeleteSoftly_givenNotFoundPostId_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.empty());

        // when
        PostNotFoundException exception =
                assertThrows(PostNotFoundException.class, () -> postRepositoryAdapter.deleteSoftly(testPostId));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.POST_NOT_FOUND);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("게시글의 소프트 삭제 여부 반환")
    void testIsDeletedSoftly_givenExistingPost_willReturnBoolean(boolean isDeletedSoftly) {
        // given
        given(postJpaRepository.findByUlid(testPostId.getValue()))
                .willReturn(Optional.of(createPublishedPostEntityBuilderWithUuid().isDeletedSoftly(isDeletedSoftly).build()));

        // when & then
        assertThat(postRepositoryAdapter.isDeletedSoftly(testPostId)).isEqualTo(isDeletedSoftly);
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 소프트 삭제 여부 확인 시 예외 반환")
    void testIsDeletedSoftly_givenNotFoundPostId_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.empty());

        // when
        PostNotFoundException exception =
                assertThrows(PostNotFoundException.class, () -> postRepositoryAdapter.isDeletedSoftly(testPostId));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.POST_NOT_FOUND);
    }

    @Test
    @DisplayName("postid로 Post 가져오기")
    void testGetPostByUlid_givenPostId_willReturnPost() {
        // given
        PostEntity postEntity = createDraftPostEntityBuilder().ulid(testPostId.getValue()).build();
        Post expectedPost = createPublishedPost();

        given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));
        given(postJpaMapper.toPost(postEntity)).willReturn(expectedPost);

        // when
        Optional<Post> result = postRepositoryAdapter.getPostByUlid(testPostId);

        // then
        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(expectedPost);
        verify(postJpaRepository).findByUlid(testPostId.getValue());
        verify(postJpaMapper).toPost(postEntity);
    }

    @Test
    @DisplayName("postid로 임시저장된 Post 가져오기")
    void testGetPostByUlid_givenDraftPostId_willReturnDraftPost() {
        // given
        PostEntity postEntity = createDraftPostEntityBuilderWithoutContent().ulid(testPostId.getValue()).build();
        Post expectedPost = createDraftPostWithEmptyValue();

        given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));
        given(postJpaMapper.toPost(postEntity)).willReturn(expectedPost);

        // when
        Optional<Post> result = postRepositoryAdapter.getPostByUlid(testPostId);

        // then
        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(expectedPost);
        verify(postJpaRepository).findByUlid(testPostId.getValue());
        verify(postJpaMapper).toPost(postEntity);
    }

    @Test
    @DisplayName("postid로 조회수 가져오기")
    void testGetViewCountByUlid_givenPostId_willReturnViewCount() {
        // given
        PostEntity postEntity = createDraftPostEntityBuilder().ulid(testPostId.getValue()).build();
        given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));

        // when
        Long result = postRepositoryAdapter.getViewCountByUlid(testPostId);

        // then
        assertThat(result).isEqualTo(postEntity.getViewCount());
        verify(postJpaRepository).findByUlid(testPostId.getValue());
    }

    @Test
    @DisplayName("조회수 업데이트 하기")
    void testUpdateViewCount_givenPostIdAndViewCount_willReturnViewCount() {
        // given
        Long newViewCount = 10L;
        int expectedAffectedRows = 1;
        given(postJpaRepository.updateViewCount(testPostId.getValue(), newViewCount)).willReturn(expectedAffectedRows);

        // when
        int result = postRepositoryAdapter.updateViewCount(testPostId,newViewCount);

        // then
        assertThat(result).isEqualTo(expectedAffectedRows);
        verify(postJpaRepository).updateViewCount(testPostId.getValue(), newViewCount);
    }

    @Test
    @DisplayName("게시글 id로 게시글 좋아요 삭제하기")
    void testDeletePostLikeByPostId_givenPostId_willDeletePostLike() {
        // given
        Post post = createPublishedPost();

        // when
        postRepositoryAdapter.deletePostLikeByPostId(post.getPostId());

        // then
        verify(postLikeJpaRepository).deleteByPostId(testPostId.getValue());
    }

    @Test
    @DisplayName("게시글 id로 게시글 북마크 삭제하기")
    void testDeletePostBookmarkByPostId_givenPostId_willDeletePostBookmark() {
        // given
        Post post = createPublishedPost();

        // when
        postRepositoryAdapter.deletePostBookmarkByPostId(post.getPostId());

        // then
        verify(postBookmarkJpaRepository).deleteByPostId(testPostId.getValue());
    }

    @Test
    @DisplayName("게시글 id로 게시글 신고 삭제 시 활동 수행")
    void testDeletePostAbuseReportByPostId_givenPostId_willDeletePostAbuseReport() {
        // given
        Post post = createPublishedPost();

        // when
        postRepositoryAdapter.deletePostAbuseReportByPostId(post.getPostId());

        // then
        verify(postAbuseReportJpaRepository).deleteByPostId(testPostId.getValue());
    }

    @Test
    @DisplayName("게시글 id로 게시글 신고 대시보드 삭제 시 활동 수행")
    void testDeletePostAbuseReportDashboardByPostId_givenPostId_willDeletePostAbuseReportDashboard() {
        // given
        Post post = createPublishedPost();

        // when
        postRepositoryAdapter.deletePostAbuseReportDashboardByPostId(post.getPostId());

        // then
        verify(postAbuseReportDashboardJpaRepository).deleteByPostUlid(testPostId.getValue());
    }

    @Test
    @DisplayName("게시글 id로 최근 본 게시글 기록 삭제하기")
    void testDeletePostRecentlyViewRecordByPostId_givenPostId_willDeleteRecentlyViewRecord() {
        // given
        Post post = createPublishedPost();

        // when
        postRepositoryAdapter.deletePostRecentlyViewRecordByPostId(post.getPostId());

        // then
        verify(postRecentlyViewRedisRepository).removePostsFromAllPostView(List.of(testPostId));
    }

}