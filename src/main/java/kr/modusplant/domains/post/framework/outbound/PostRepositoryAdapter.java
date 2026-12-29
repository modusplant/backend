package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.*;
import kr.modusplant.domains.post.domain.aggregate.Post;
import kr.modusplant.domains.post.domain.exception.AuthorNotFoundException;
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
import kr.modusplant.domains.post.usecase.port.repository.PostRepository;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.PostAutoAbuseReportJpaRepository;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PostRepositoryAdapter implements PostRepository {
    private final PostJpaMapper postJpaMapper;
    private final PostJpaRepository postJpaRepository;
    private final MemberJpaRepository authorJpaRepository;
    private final PrimaryCategoryJpaRepository primaryCategoryJpaRepository;
    private final SecondaryCategoryJpaRepository secondaryCategoryJpaRepository;
    private final PostViewCountRedisRepository postViewCountRedisRepository;
    private final PostLikeJpaRepository postLikeJpaRepository;
    private final PostBookmarkJpaRepository postBookmarkJpaRepository;
    private final PostAbuseReportJpaRepository postAbuseReportJpaRepository;
    private final PostAbuseReportDashboardJpaRepository postAbuseReportDashboardJpaRepository;
    private final PostAutoAbuseReportJpaRepository postAutoAbuseReportJpaRepository;
    private final PostRecentlyViewRedisRepository postRecentlyViewRedisRepository;

    @Override
    public PostId save(Post post) {
        // post : category id, title, content는 null일수도 있음
        MemberEntity authorEntity = authorJpaRepository.findByUuid(post.getPostAuthorId().getValue()).orElseThrow(AuthorNotFoundException::new);
        PrimaryCategoryEntity primaryCategoryEntity = post.getPrimaryCategoryId() != null
                ? primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue()).orElseThrow(() -> new InvalidValueException(PostErrorCode.INVALID_CATEGORY_ID, "primaryCategoryId"))
                : null;
        SecondaryCategoryEntity secondaryCategoryEntity = post.getSecondaryCategoryId() != null
                ? secondaryCategoryJpaRepository.findById(post.getSecondaryCategoryId().getValue())
                    .filter(secondaryCategory -> secondaryCategory.getPrimaryCategory().equals(primaryCategoryEntity))
                    .orElseThrow(() -> new InvalidValueException(PostErrorCode.INVALID_CATEGORY_ID, "secondaryCategoryId"))
                : null;
        PostEntity savedPostEntity = postJpaRepository.save(
                postJpaMapper.toPostEntity(post, authorEntity, primaryCategoryEntity,secondaryCategoryEntity,0L)
        );
        return PostId.create(savedPostEntity.getUlid());
    }

    @Override
    public void update(Post post) {
        PostEntity postEntity = postJpaRepository.findByUlid(post.getPostId().getValue()).orElseThrow(PostNotFoundException::new);
        PrimaryCategoryEntity primaryCategoryEntity = post.getPrimaryCategoryId() != null
                ? primaryCategoryJpaRepository.findById(post.getPrimaryCategoryId().getValue()).orElseThrow(() -> new InvalidValueException(PostErrorCode.INVALID_CATEGORY_ID, "primaryCategoryId"))
                : null;
        SecondaryCategoryEntity secondaryCategoryEntity = post.getSecondaryCategoryId() != null
                ? secondaryCategoryJpaRepository.findById(post.getSecondaryCategoryId().getValue())
                    .filter(secondaryCategory -> secondaryCategory.getPrimaryCategory().equals(primaryCategoryEntity))
                    .orElseThrow(() -> new InvalidValueException(PostErrorCode.INVALID_CATEGORY_ID, "secondaryCategoryId"))
                : null;
        postEntity.updatePrimaryCategory(primaryCategoryEntity);
        postEntity.updateSecondaryCategory(secondaryCategoryEntity);
        applyCachedViewCount(postEntity, post.getPostId());
        postEntity.updateTitle(post.getPostContent().getTitle());
        postEntity.updateContent(post.getPostContent().getContent());
        postEntity.updateThumbnailPath(post.getPostContent().getThumbnailPath());
        LocalDateTime now = LocalDateTime.now();
        postEntity.updateEditedAt(now);
        if (!postEntity.getIsPublished()) {
            postEntity.updatePublishedAt(post.getStatus().isPublished() ? now : null);
            postEntity.updateIsPublished(post.getStatus().isPublished());
        }
        postJpaRepository.save(postEntity);
    }

    @Override
    public void delete(Post post) {
        postJpaRepository.deleteByUlid(post.getPostId().getValue());
    }

    @Override
    public void deleteSoftly(PostId postId) {
        PostEntity postEntity = postJpaRepository.findByUlid(postId.getValue()).orElseThrow(PostNotFoundException::new);
        applyCachedViewCount(postEntity, postId);
        postEntity.markAsDeletedSoftly();
        postJpaRepository.save(postEntity);
    }

    @Override
    public boolean isDeletedSoftly(PostId postId) {
        return postJpaRepository.findByUlid(postId.getValue()).orElseThrow(PostNotFoundException::new).getIsDeletedSoftly();
    }

    @Override
    public Optional<Post> getPostByUlid(PostId postId) {
        return postJpaRepository.findByUlid(postId.getValue()).map(postJpaMapper::toPost);
    }

    @Override
    public Long getViewCountByUlid(PostId postId) {
        return postJpaRepository.findByUlid(postId.getValue()).orElseThrow(PostNotFoundException::new).getViewCount();
    }

    @Override
    public int updateViewCount(PostId postId, Long viewCount) {
        return postJpaRepository.updateViewCount(postId.getValue(),viewCount);
    }

    @Override
    public void deletePostLikeByPostId(PostId postId) {
        postLikeJpaRepository.deleteByPostId(postId.getValue());
    }

    @Override
    public void deletePostBookmarkByPostId(PostId postId) {
        postBookmarkJpaRepository.deleteByPostId(postId.getValue());
    }

    @Override
    public void deletePostAbuseReportByPostId(PostId postId) {
        postAbuseReportJpaRepository.deleteByPostId(postId.getValue());
    }

    @Override
    public void deletePostAbuseReportDashboardByPostId(PostId postId) {
        postAbuseReportDashboardJpaRepository.deleteByPostUlid(postId.getValue());
    }

    @Override
    public void deletePostAutoAbuseReportByPostId(PostId postId) {
        postAutoAbuseReportJpaRepository.deleteByPostUlid(postId.getValue());
    }

    @Override
    public void deletePostRecentlyViewRecordByPostId(PostId postId) {
        postRecentlyViewRedisRepository.removePostsFromAllPostView(List.of(postId));
    }

    private void applyCachedViewCount(PostEntity postEntity, PostId postId) {
        Long viewCount = postViewCountRedisRepository.read(postId);
        if (viewCount != null && viewCount > postEntity.getViewCount()) postEntity.updateViewCount(viewCount);
    }
}
