package kr.modusplant.domains.post.adapter.controller;

import com.fasterxml.jackson.databind.JsonNode;
import kr.modusplant.domains.post.adapter.helper.PostValidationHelper;
import kr.modusplant.domains.post.domain.aggregate.Post;
import kr.modusplant.domains.post.domain.event.PostDeleteEvent;
import kr.modusplant.domains.post.domain.exception.ContentProcessingException;
import kr.modusplant.domains.post.domain.exception.PostAccessDeniedException;
import kr.modusplant.domains.post.domain.exception.PostNotFoundException;
import kr.modusplant.domains.post.domain.vo.*;
import kr.modusplant.domains.post.usecase.port.mapper.PostMapper;
import kr.modusplant.domains.post.usecase.port.processor.ContentDataProcessorPort;
import kr.modusplant.domains.post.usecase.port.repository.*;
import kr.modusplant.domains.post.usecase.record.ContentProcessRecord;
import kr.modusplant.domains.post.usecase.record.PostDetailReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import kr.modusplant.domains.post.usecase.request.FileOrder;
import kr.modusplant.domains.post.usecase.request.PostCategoryRequest;
import kr.modusplant.domains.post.usecase.request.PostFileUploadRequest;
import kr.modusplant.domains.post.usecase.request.PostRequest;
import kr.modusplant.domains.post.usecase.response.*;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.event.PostProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordInspectionAndMaskingResult;
import kr.modusplant.shared.library.aws.service.PendingFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PostController {
    private final PostMapper postMapper;
    private final PostRepository postRepository;
    private final PostQueryRepository postQueryRepository;
    private final PostQueryForMemberRepository postQueryForMemberRepository;
    private final ContentDataProcessorPort contentDataProcessorPort;
    private final PostViewCountRepository postViewCountRepository;
    private final PostViewLockRepository postViewLockRepository;
    private final PostRecentlyViewRepository postRecentlyViewRepository;
    private final PostValidationHelper postValidationHelper;
    private final PendingFileService pendingFileService;
    private final ProhibitedWordHolder prohibitedWordHolder;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Value("${redis.ttl.view_count}")
    private long ttlMinutes;

    public CursorLatestSortedPageResponse<PostSummaryResponse> getAll(PostCategoryRequest postCategoryRequest, UUID currentMemberUuid, String lastUlid, int size) {
        Integer primaryCategoryId = postCategoryRequest.primaryCategoryId();
        List<Integer> secondaryCategoryIds = postCategoryRequest.secondaryCategoryIds();
        List<PostSummaryReadModel> readModels = postQueryRepository.findByCategoryWithCursor(
                primaryCategoryId != null ? PrimaryCategoryId.create(primaryCategoryId) : null,
                // 요청 파라미터의 빈 항목(예: "1,")은 null 요소로 바인딩됨
                secondaryCategoryIds != null
                        ? secondaryCategoryIds.stream().filter(Objects::nonNull).map(SecondaryCategoryId::create).toList()
                        : null,
                currentMemberUuid,
                lastUlid != null ? PostId.create(lastUlid) : null,
                size
        );
        boolean hasNext = readModels.size() > size;
        List<PostSummaryResponse> responses = readModels.stream()
                .limit(size)
                .map(readModel -> postMapper.toPostSummaryResponse(readModel,getJsonNodeContentPreview(readModel.content(),readModel.thumbnailPath()))).toList();
        String nextUlid = hasNext && !responses.isEmpty() ? responses.getLast().ulid() : null;
        return CursorLatestSortedPageResponse.of(responses, nextUlid, hasNext);
    }

    public PostDetailResponse getByUlid(String ulid, UUID currentMemberUuid, UUID guestId) {
        PostId postId = PostId.create(ulid);
        postValidationHelper.validateIfPostIsNotDeletedSoftly(postId);
        return postQueryRepository.findPostDetailByPostId(postId,currentMemberUuid)
                .filter(PostDetailReadModel::isPublished)
                .map(postDetail -> {
                    increaseViewCount(ulid,currentMemberUuid,guestId);
                    postRecentlyViewRepository.recordViewPost(currentMemberUuid,postId);
                    return postMapper.toPostDetailResponse(
                            postDetail,
                            (postDetail.imagePath() != null && !postDetail.imagePath().isBlank()) ? contentDataProcessorPort.getS3SrcUrl(postDetail.imagePath()) : null,
                            getJsonNodeContent(postDetail.content()),
                            readViewCount(ulid)
                    );
                }).orElseThrow(PostNotFoundException::new);
    }

    public PostDetailDataResponse getDataByUlid(String ulid, UUID currentMemberUuid) {
        PostId postId = PostId.create(ulid);
        postValidationHelper.validateIfPostIsNotDeletedSoftly(postId);
        return postQueryRepository.findPostDetailDataByPostId(postId)
                .filter(postDetailData -> postDetailData.isPublished() || postDetailData.authorUuid().equals(currentMemberUuid))
                .map(postDetailData -> postMapper.toPostDetailDataResponse(
                        postDetailData,
                        getJsonNodeContentWithFileKey(postDetailData.content()),
                        contentDataProcessorPort.extractOriginalFilenameFromFileKey(postDetailData.thumbnailPath())))
                .orElseThrow(PostNotFoundException::new);
    }

    public List<PostFileUploadUrlResponse> getUploadUrls(List<PostFileUploadRequest> files) {
        List<PostFileUploadUrlResponse> result = contentDataProcessorPort.getMultipleUploadUrls(files);
        List<String> issuedFileKeys = result.stream().map(PostFileUploadUrlResponse::fileKey).toList();
        pendingFileService.trackPendingFiles(issuedFileKeys);
        return result;
    }

    @Transactional
    public void createPost(PostRequest postRequest, boolean isPublished, UUID currentMemberUuid) throws IOException {
        PostAuthorId postAuthorId = PostAuthorId.fromUuid(currentMemberUuid);
        ProhibitedWordInspectionAndMaskingResult titleResult =
                prohibitedWordHolder.inspectAndMaskProhibitedWord(postRequest.title());
        ProhibitedWordInspectionAndMaskingResult contentTextResult =
                prohibitedWordHolder.inspectAndMaskProhibitedWord(postRequest.contentText());
        Post post;
        if (isPublished) {  // 발행 게시글 생성
            PrimaryCategoryId primaryCategoryId = PrimaryCategoryId.create(postRequest.primaryCategoryId());
            SecondaryCategoryId secondaryCategoryId = SecondaryCategoryId.create(postRequest.secondaryCategoryId());
            ContentProcessRecord contentProcessRecord = contentDataProcessorPort.generateContentJson(contentTextResult.maskedText(), postRequest.contentFiles(), postRequest.thumbnailFilename(), List.of());
            post = Post.createPublished(postAuthorId, primaryCategoryId, secondaryCategoryId,  PostContent.create(titleResult.maskedText(), contentProcessRecord.content(), contentProcessRecord.thumbnailPath()));
        } else {            // 임시저장 게시글 생성
            PrimaryCategoryId primaryCategoryId = postRequest.primaryCategoryId() != null ? PrimaryCategoryId.create(postRequest.primaryCategoryId()) : null;
            SecondaryCategoryId secondaryCategoryId = postRequest.secondaryCategoryId() != null ? SecondaryCategoryId.create(postRequest.secondaryCategoryId()) : null;
            ContentProcessRecord result = (postRequest.contentText() == null && postRequest.contentFiles() == null)
                    ? new ContentProcessRecord(null,null)
                    : contentDataProcessorPort.generateContentJson(contentTextResult.maskedText(), postRequest.contentFiles(), postRequest.thumbnailFilename(), List.of());
            post = Post.createDraft(postAuthorId, primaryCategoryId, secondaryCategoryId, PostContent.createDraft(titleResult.maskedText(), result.content(), result.thumbnailPath()));
        }
        PostId savedPostId = postRepository.save(post);
        pendingFileService.untrackPendingFiles(extractFileKeys(postRequest.contentFiles()));
        if (!(titleResult.matches().isEmpty() && contentTextResult.matches().isEmpty())) {
            applicationEventPublisher.publishEvent(PostProhibitedWordMatchInspectedEvent.create(
                    savedPostId.getValue(), List.of(titleResult.matches(), contentTextResult.matches()),
                    titleResult.isMaskCharacterPresent() || contentTextResult.isMaskCharacterPresent()));
        }
    }

    @Transactional
    public void updatePost(String ulid, PostRequest postRequest, boolean isPublished, UUID currentMemberUuid) throws IOException {
        PostId postId = PostId.create(ulid);
        postValidationHelper.validateIfPostIsNotDeletedSoftly(postId);
        Post post = postRepository.getPostByUlid(postId).orElseThrow(PostNotFoundException::new);
        if (!post.getPostAuthorId().equals(PostAuthorId.fromUuid(currentMemberUuid))) {
            throw new PostAccessDeniedException();
        }
        // 기존 filekey 목록 미리 추출
        List<String> oldFileKeys = contentDataProcessorPort.extractFileKeysFromContent(post.getPostContent().getContent());

        ProhibitedWordInspectionAndMaskingResult titleResult =
                prohibitedWordHolder.inspectAndMaskProhibitedWord(postRequest.title());
        ProhibitedWordInspectionAndMaskingResult contentTextResult =
                prohibitedWordHolder.inspectAndMaskProhibitedWord(postRequest.contentText());

        // 게시글 검증 수행
        if (isPublished) {
            ContentProcessRecord contentProcessRecord = contentDataProcessorPort.generateContentJson(contentTextResult.maskedText(), postRequest.contentFiles(), postRequest.thumbnailFilename(), oldFileKeys);
            post.update(
                    PostAuthorId.fromUuid(currentMemberUuid),
                    PrimaryCategoryId.create(postRequest.primaryCategoryId()),
                    SecondaryCategoryId.create(postRequest.secondaryCategoryId()),
                    PostContent.create(titleResult.maskedText(), contentProcessRecord.content(), contentProcessRecord.thumbnailPath()),
                    PostStatus.published()
            );
        } else {
            ContentProcessRecord result = (postRequest.contentText() == null && postRequest.contentFiles() == null)
                    ? new ContentProcessRecord(null,null)
                    : contentDataProcessorPort.generateContentJson(contentTextResult.maskedText(), postRequest.contentFiles(), postRequest.thumbnailFilename(), oldFileKeys);
            post.updateDraft(
                    PostAuthorId.fromUuid(currentMemberUuid),
                    postRequest.primaryCategoryId() != null ? PrimaryCategoryId.create(postRequest.primaryCategoryId()) : null,
                    postRequest.secondaryCategoryId() != null ? SecondaryCategoryId.create(postRequest.secondaryCategoryId()) : null,
                    PostContent.createDraft(titleResult.maskedText(), result.content(), result.thumbnailPath())
            );
        }
        postRepository.update(post);
        // 새로 업로드된 fileKey만 추적 해제하고, 수정된 내용에서 빠진 기존 fileKey만 삭제
        List<String> newFileKeys = extractFileKeys(postRequest.contentFiles());
        pendingFileService.untrackPendingFiles(newFileKeys.stream().filter(fileKey -> !oldFileKeys.contains(fileKey)).toList());
        contentDataProcessorPort.deleteFilesWithFileKeys(oldFileKeys.stream().filter(fileKey -> !newFileKeys.contains(fileKey)).toList());
        applicationEventPublisher.publishEvent(PostProhibitedWordMatchInspectedEvent.create(
                ulid, List.of(titleResult.matches(), contentTextResult.matches()),
                titleResult.isMaskCharacterPresent() || contentTextResult.isMaskCharacterPresent()));
    }

    @Transactional
    public void deletePost(String ulid, UUID currentMemberUuid) {
        PostId postId = PostId.create(ulid);
        postValidationHelper.validateIfPostIsNotDeletedSoftly(postId);
        Post post = postRepository.getPostByUlid(postId).orElseThrow(PostNotFoundException::new);
        if (!post.getPostAuthorId().equals(PostAuthorId.fromUuid(currentMemberUuid))) {
            throw new PostAccessDeniedException();
        }
        postRepository.deleteSoftly(post.getPostId());
        applicationEventPublisher.publishEvent(PostDeleteEvent.create(ulid));
    }

    public Long readViewCount(String ulid) {
        postValidationHelper.validateIfPostIsNotDeletedSoftly(PostId.create(ulid));
        Long redisViewCount = postViewCountRepository.read(PostId.create(ulid));
        if (redisViewCount != null) {
            return redisViewCount;
        }
        Long dbViewCount = postRepository.getViewCountByUlid(PostId.create(ulid));
        postViewCountRepository.writeIfAbsent(PostId.create(ulid), dbViewCount);
        return dbViewCount;
    }

    @Transactional
    public Long increaseViewCount(String ulid, UUID currentMemberUuid, UUID guestId) {
        postValidationHelper.validateIfPostIsNotDeletedSoftly(PostId.create(ulid));
        // 조회수 어뷰징 정책 - 사용자는 게시글 1개당 ttl에 1번 조회수 증가
        boolean isLocked = true;
        if (currentMemberUuid != null) {
            isLocked = !postViewLockRepository.lock(PostId.create(ulid), currentMemberUuid, ttlMinutes);
        } else if (guestId != null) {
            isLocked = !postViewLockRepository.lockAnonymous(PostId.create(ulid),guestId,ttlMinutes);
        }
        if (isLocked) {
            return readViewCount(ulid);
        }
        // 조회수 증가
        Long increasedViewCount = postViewCountRepository.increaseIfPresent(PostId.create(ulid));
        if (increasedViewCount != null) {
            return increasedViewCount;
        }
        return postViewCountRepository.increaseFromBase(PostId.create(ulid), postRepository.getViewCountByUlid(PostId.create(ulid)));
    }

    public OffsetPageResponse<PostSummaryResponse> getByMemberUuid(UUID memberUuid, int page, int size) {
        return OffsetPageResponse.from(
                postQueryForMemberRepository.findPublishedByAuthMemberWithOffset(PostAuthorId.fromUuid(memberUuid),page,size)
                        .map(postModel -> postMapper.toPostSummaryResponse(postModel,getJsonNodeContentPreview(postModel.content(),postModel.thumbnailPath()))));
    }

    public OffsetPageResponse<DraftPostResponse> getDraftByMemberUuid(UUID currentMemberUuid, int page, int size) {
        return OffsetPageResponse.from(
                postQueryForMemberRepository.findDraftByAuthMemberWithOffset(PostAuthorId.fromUuid(currentMemberUuid),page,size)
                        .map(postModel -> postMapper.toDraftPostResponse(postModel, getJsonNodeContentPreview(postModel.content(),postModel.thumbnailPath()))));
    }

    public OffsetPageResponse<PostSummaryResponse> getRecentlyViewByMemberUuid(UUID currentMemberUuid, int page, int size) {
        List<PostId> postIds = postRecentlyViewRepository.getRecentlyViewPostIds(currentMemberUuid,page,size);
        long totalElements = postRecentlyViewRepository.getTotalRecentlyViewPosts(currentMemberUuid);
        if (postIds.isEmpty()) {
            return OffsetPageResponse.from(new PageImpl<>(List.of(),PageRequest.of(page,size),totalElements));
        }
        List<PostSummaryResponse> postsPages = postQueryForMemberRepository.findByIds(postIds,currentMemberUuid)
                .stream()
                .map(postModel -> postMapper.toPostSummaryResponse(postModel, getJsonNodeContentPreview(postModel.content(),postModel.thumbnailPath())))
                .toList();
        return OffsetPageResponse.from(new PageImpl<>(postsPages,PageRequest.of(page,size),totalElements));
    }

    public OffsetPageResponse<PostSummaryResponse> getLikedByMemberUuid(UUID currentMemberUuid, int page, int size) {
        return OffsetPageResponse.from(
                postQueryForMemberRepository.findLikedByMemberWithOffset(currentMemberUuid,page,size)
                        .map(postModel -> postMapper.toPostSummaryResponse(postModel, getJsonNodeContentPreview(postModel.content(),postModel.thumbnailPath()))));
    }

    public OffsetPageResponse<PostSummaryResponse> getBookmarkedByMemberUuid(UUID currentMemberUuid, int page, int size) {
        return OffsetPageResponse.from(
                postQueryForMemberRepository.findBookmarkedByMemberWithOffset(currentMemberUuid,page,size)
                        .map(postModel -> postMapper.toPostSummaryResponse(postModel, getJsonNodeContentPreview(postModel.content(),postModel.thumbnailPath())))
        );
    }

    private JsonNode getJsonNodeContentPreview(JsonNode content, String thumbnailPath) {
        if (content == null) return null;
        JsonNode contentPreview;
        try {
            contentPreview = contentDataProcessorPort.convertToPreview(content, thumbnailPath);
        } catch (IOException e) {
            throw new ContentProcessingException();
        }
        return contentPreview;
    }

    private JsonNode getJsonNodeContent(JsonNode content) {
        if (content == null) return null;
        JsonNode newContent;
        try {
            newContent = contentDataProcessorPort.convertFileSrcToFullFileSrc(content);
        } catch (IOException e) {
            throw new ContentProcessingException();
        }
        return newContent;
    }

    private JsonNode getJsonNodeContentWithFileKey(JsonNode content) {
        if (content == null) return null;
        JsonNode newContent;
        try {
            newContent = contentDataProcessorPort.convertFileSrcToFullFileSrcWithFileKey(content);
        } catch (IOException e) {
            throw new ContentProcessingException();
        }
        return newContent;
    }

    private List<String> extractFileKeys(List<FileOrder> contentFiles) {
        return contentFiles != null
                ? contentFiles.stream().map(FileOrder::fileKey).toList()
                : List.of();
    }
}
