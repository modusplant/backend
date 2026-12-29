package kr.modusplant.domains.post.adapter.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import kr.modusplant.domains.post.adapter.helper.PostValidationHelper;
import kr.modusplant.domains.post.adapter.mapper.PostMapperImpl;
import kr.modusplant.domains.post.common.util.domain.aggregate.PostTestUtils;
import kr.modusplant.domains.post.common.util.usecase.model.PostReadModelTestUtils;
import kr.modusplant.domains.post.common.util.usecase.request.PostFileUploadRequestTestUtils;
import kr.modusplant.domains.post.common.util.usecase.request.PostRequestTestUtils;
import kr.modusplant.domains.post.common.util.usecase.response.PostFileUploadUrlResponseTestUtils;
import kr.modusplant.domains.post.common.util.usecase.response.PostResponseTestUtils;
import kr.modusplant.domains.post.domain.aggregate.Post;
import kr.modusplant.domains.post.domain.event.PostDeleteEvent;
import kr.modusplant.domains.post.domain.exception.EmptyValueException;
import kr.modusplant.domains.post.domain.exception.PostAccessDeniedException;
import kr.modusplant.domains.post.domain.exception.PostNotFoundException;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.domains.post.domain.vo.PostAuthorId;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.usecase.port.mapper.PostMapper;
import kr.modusplant.domains.post.usecase.port.processor.ContentDataProcessorPort;
import kr.modusplant.domains.post.usecase.port.repository.*;
import kr.modusplant.domains.post.usecase.record.ContentProcessRecord;
import kr.modusplant.domains.post.usecase.record.DraftPostReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import kr.modusplant.domains.post.usecase.request.PostCategoryRequest;
import kr.modusplant.domains.post.usecase.request.PostFileUploadRequest;
import kr.modusplant.domains.post.usecase.request.PostRequest;
import kr.modusplant.domains.post.usecase.response.*;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordHolderTestUtils;
import kr.modusplant.infrastructure.prohibitedword.event.PostProhibitedWordMatchInspectedEvent;
import kr.modusplant.shared.exception.NotAccessibleException;
import kr.modusplant.shared.library.aws.service.PendingFileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PostFileConstant.TEST_IMAGE_JPG_FILE_KEY;
import static kr.modusplant.domains.post.common.constant.PostFileConstant.TEST_VIDEO_MP4_FILE_KEY;
import static kr.modusplant.domains.post.common.constant.PostJsonNodeConstant.*;
import static kr.modusplant.domains.post.common.constant.PrimaryCategoryConstant.TEST_COMM_PRIMARY_CATEGORY_ID;
import static kr.modusplant.domains.post.common.constant.SecondaryCategoryConstant.TEST_COMM_SECONDARY_CATEGORY_ID_1;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

class PostControllerTest implements PostTestUtils, PostReadModelTestUtils, PostRequestTestUtils, PostResponseTestUtils, PostFileUploadRequestTestUtils, PostFileUploadUrlResponseTestUtils {
    private final PostMapper postMapper = new PostMapperImpl();
    private final PostRepository postRepository = Mockito.mock(PostRepository.class);
    private final PostQueryRepository postQueryRepository = Mockito.mock(PostQueryRepository.class);
    private final PostQueryForMemberRepository postQueryForMemberRepository = Mockito.mock(PostQueryForMemberRepository.class);
    private final ContentDataProcessorPort contentDataProcessorPort = Mockito.mock(ContentDataProcessorPort.class);
    private final PostViewCountRepository postViewCountRepository = Mockito.mock(PostViewCountRepository.class);
    private final PostViewLockRepository postViewLockRepository = Mockito.mock(PostViewLockRepository.class);
    private final PostRecentlyViewRepository postRecentlyViewRepository = Mockito.mock(PostRecentlyViewRepository.class);
    private final PostValidationHelper postValidationHelper = Mockito.mock(PostValidationHelper.class);
    private final PendingFileService pendingFileService = Mockito.mock(PendingFileService.class);
    private final ProhibitedWordHolder prohibitedWordHolder = ProhibitedWordHolderTestUtils.createProhibitedWordHolder();
    private final ApplicationEventPublisher applicationEventPublisher = Mockito.mock(ApplicationEventPublisher.class);
    private final PostController postController = new PostController(postMapper, postRepository, postQueryRepository, postQueryForMemberRepository, contentDataProcessorPort, postViewCountRepository,postViewLockRepository, postRecentlyViewRepository, postValidationHelper, pendingFileService, prohibitedWordHolder, applicationEventPublisher);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(postController, "ttlMinutes", 10L);
    }

    private void givenPostDeletedSoftly() {
        willThrow(new NotAccessibleException(PostErrorCode.SOFTLY_DELETED_POST, "post", TEST_POST_ULID))
                .given(postValidationHelper).validateIfPostIsNotDeletedSoftly(testPostId);
    }

    @Test
    @DisplayName("모든 발행된 게시글 조회")
    void testGetAll_givenCategoryAndCursor_willReturnCursorPageResponse() throws IOException {
        // given
        PostCategoryRequest categoryRequest = new PostCategoryRequest(testPrimaryCategoryId.getValue(), List.of(testSecondaryCategoryId.getValue()));
        UUID memberUuid = MEMBER_BASIC_USER_UUID;
        int size = 10;
        List<PostSummaryReadModel> readModels = List.of(TEST_POST_SUMMARY_READ_MODEL);

        given(postQueryRepository.findByCategoryWithCursor(testPrimaryCategoryId, List.of(testSecondaryCategoryId), memberUuid, testPostId, size)).willReturn(readModels);
        given(contentDataProcessorPort.convertToPreview(any(JsonNode.class),any(String.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);

        // when
        CursorLatestSortedPageResponse<PostSummaryResponse> result = postController.getAll(categoryRequest, memberUuid, TEST_POST_ULID, size);

        // then
        assertThat(result).isNotNull();
        assertThat(result.posts()).hasSize(1);
        assertThat(result.posts().getFirst().ulid()).isEqualTo(TEST_POST_SUMMARY_READ_MODEL.ulid());
        assertThat(result.nextUlid()).isNull();
        assertThat(result.hasNext()).isFalse();

        verify(postQueryRepository).findByCategoryWithCursor(testPrimaryCategoryId, List.of(testSecondaryCategoryId), memberUuid, testPostId, size);
        verify(contentDataProcessorPort).convertToPreview(TEST_POST_SUMMARY_READ_MODEL.content(),TEST_POST_SUMMARY_READ_MODEL.thumbnailPath());
    }

    @Test
    @DisplayName("카테고리와 커서 없이 모든 발행된 게시글 조회")
    void testGetAll_givenNullCategoryAndNullCursor_willReturnCursorPageResponse() {
        // given
        int size = 10;
        given(postQueryRepository.findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, null, size)).willReturn(List.of());

        // when
        CursorLatestSortedPageResponse<PostSummaryResponse> result =
                postController.getAll(new PostCategoryRequest(null, null), MEMBER_BASIC_USER_UUID, null, size);

        // then
        assertThat(result.posts()).isEmpty();
        verify(postQueryRepository).findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, null, size);
    }

    @Test
    @DisplayName("null 요소가 섞인 2차 카테고리로 조회 시 null 요소를 제외하고 조회")
    void testGetAll_givenSecondaryCategoriesWithNullElement_willReturnCursorPageResponse() {
        // given
        int size = 10;
        PostCategoryRequest categoryRequest = new PostCategoryRequest(
                testPrimaryCategoryId.getValue(), Arrays.asList(testSecondaryCategoryId.getValue(), null));

        // when
        postController.getAll(categoryRequest, MEMBER_BASIC_USER_UUID, null, size);

        // then
        verify(postQueryRepository).findByCategoryWithCursor(
                testPrimaryCategoryId, List.of(testSecondaryCategoryId), MEMBER_BASIC_USER_UUID, null, size);
    }

    @Test
    @DisplayName("회원인 경우 ULID로 발행된 게시글 상세 조회")
    void testGetByUlid_givenUlidAndMemberUuid_willReturnPostDetail() throws IOException {
        // given
        Long viewCount = 100L;

        given(postQueryRepository.findPostDetailByPostId(any(PostId.class), eq(MEMBER_BASIC_USER_UUID))).willReturn(Optional.of(TEST_PUBLISHED_POST_DETAIL_READ_MODEL));
        given(contentDataProcessorPort.convertFileSrcToFullFileSrc(any(JsonNode.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);
        given(postViewLockRepository.lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), anyLong())).willReturn(true);
        given(postViewCountRepository.increaseIfPresent(any(PostId.class))).willReturn(viewCount);
        doNothing().when(postRecentlyViewRepository).recordViewPost(any(UUID.class), any(PostId.class));
        given(postViewCountRepository.read(any(PostId.class))).willReturn(viewCount);

        // when
        PostDetailResponse result = postController.getByUlid(TEST_POST_ULID, MEMBER_BASIC_USER_UUID,null);

        // then
        assertThat(result).isNotNull();
        assertThat(result.ulid()).isEqualTo(TEST_POST_ULID);
        verify(postQueryRepository).findPostDetailByPostId(any(PostId.class), eq(MEMBER_BASIC_USER_UUID));
        verify(contentDataProcessorPort).convertFileSrcToFullFileSrc(any(JsonNode.class));
        verify(postViewLockRepository).lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), anyLong());
        verify(postViewCountRepository).increaseIfPresent(any(PostId.class));
        verify(postRecentlyViewRepository).recordViewPost(eq(MEMBER_BASIC_USER_UUID), any(PostId.class));
        verify(postViewCountRepository).read(any(PostId.class));
    }

    @Test
    @DisplayName("비회원인 경우 ULID로 발행된 게시글 상세 조회")
    void testGetByUlid_givenUlidAndGuestId_willReturnPostDetail() throws IOException {
        // given
        Long viewCount = 100L;
        UUID guestId = UUID.randomUUID();

        given(postQueryRepository.findPostDetailByPostId(any(PostId.class), isNull())).willReturn(Optional.of(TEST_PUBLISHED_POST_DETAIL_READ_MODEL));
        given(contentDataProcessorPort.convertFileSrcToFullFileSrc(any(JsonNode.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);
        given(postViewLockRepository.lockAnonymous(any(PostId.class), eq(guestId), anyLong())).willReturn(true);
        given(postViewCountRepository.increaseIfPresent(any(PostId.class))).willReturn(viewCount);
        doNothing().when(postRecentlyViewRepository).recordViewPost(isNull(), any(PostId.class));
        given(postViewCountRepository.read(any(PostId.class))).willReturn(viewCount);

        // when
        PostDetailResponse result = postController.getByUlid(TEST_POST_ULID,null, guestId);

        // then
        assertThat(result).isNotNull();
        assertThat(result.ulid()).isEqualTo(TEST_POST_ULID);
        verify(postQueryRepository).findPostDetailByPostId(any(PostId.class), isNull());
        verify(contentDataProcessorPort).convertFileSrcToFullFileSrc(any(JsonNode.class));
        verify(postViewLockRepository).lockAnonymous(any(PostId.class), eq(guestId), anyLong());
        verify(postViewCountRepository).increaseIfPresent(any(PostId.class));
        verify(postRecentlyViewRepository).recordViewPost(isNull(), any(PostId.class));
        verify(postViewCountRepository).read(any(PostId.class));
    }

    @Test
    @DisplayName("삭제된 게시글의 상세 조회 시 예외 반환")
    void testGetByUlid_givenDeletedPost_willThrowException() {
        // given
        givenPostDeletedSoftly();

        // when
        NotAccessibleException exception = assertThrows(NotAccessibleException.class, () -> postController.getByUlid(TEST_POST_ULID, MEMBER_BASIC_USER_UUID, null));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        verifyNoInteractions(postQueryRepository, postViewCountRepository, postRecentlyViewRepository);
    }

    @Test
    @DisplayName("작성자가 ULID로 게시된 게시글 데이터 조회하기")
    void testGetDataByUlid_givenPublishedPostAndAuthor_willReturnPostDetail() throws IOException {
        // given
        given(postQueryRepository.findPostDetailDataByPostId(any(PostId.class))).willReturn(Optional.of(TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL));
        given(contentDataProcessorPort.convertFileSrcToFullFileSrcWithFileKey(any(JsonNode.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);
        given(contentDataProcessorPort.extractOriginalFilenameFromFileKey(anyString())).willReturn(TEST_POST_CONTENT_THUMBNAIL_FILENAME);

        // when
        PostDetailDataResponse result = postController.getDataByUlid(TEST_POST_ULID,MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isNotNull();
        verify(postQueryRepository).findPostDetailDataByPostId(any(PostId.class));
        verify(contentDataProcessorPort).convertFileSrcToFullFileSrcWithFileKey(any(JsonNode.class));
        verify(contentDataProcessorPort).extractOriginalFilenameFromFileKey(anyString());
    }

    @Test
    @DisplayName("작성자가 ULID로 임시저장 게시글 데이터 조회하기")
    void testGetDataByUlid_givenDraftPostAndAuthor_willReturnPostDetail() throws IOException {
        // given
        given(postQueryRepository.findPostDetailDataByPostId(any(PostId.class))).willReturn(Optional.of(TEST_DRAFT_POST_DETAIL_DATA_READ_MODEL));
        given(contentDataProcessorPort.convertFileSrcToFullFileSrcWithFileKey(any(JsonNode.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);
        given(contentDataProcessorPort.extractOriginalFilenameFromFileKey(anyString())).willReturn(TEST_POST_CONTENT_THUMBNAIL_FILENAME);

        // when
        PostDetailDataResponse result = postController.getDataByUlid(TEST_POST_ULID, MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isNotNull();
        verify(postQueryRepository).findPostDetailDataByPostId(any(PostId.class));
        verify(contentDataProcessorPort).convertFileSrcToFullFileSrcWithFileKey(any(JsonNode.class));
        verify(contentDataProcessorPort).extractOriginalFilenameFromFileKey(anyString());
    }

    @Test
    @DisplayName("작성자가 아닐 때, ULID로 임시저장 게시글 데이터 조회 불가")
    void testGetDataByUlid_givenDraftPostAndNonAuthor_willReturnEmpty() throws IOException {
        // given
        UUID otherMemberUuid = UUID.randomUUID();

        given(postQueryRepository.findPostDetailDataByPostId(any(PostId.class))).willReturn(Optional.of(TEST_DRAFT_POST_DETAIL_DATA_READ_MODEL));

        // when & then
        assertThatThrownBy(() -> postController.getDataByUlid(TEST_POST_ULID, otherMemberUuid))
                .isInstanceOf(PostNotFoundException.class);
        verify(postQueryRepository).findPostDetailDataByPostId(any(PostId.class));
        verify(contentDataProcessorPort, never()).convertFileSrcToFullFileSrcWithFileKey(any(JsonNode.class));
        verify(contentDataProcessorPort, never()).extractOriginalFilenameFromFileKey(anyString());
    }

    @Test
    @DisplayName("삭제된 게시글의 데이터 조회 시 예외 반환")
    void testGetDataByUlid_givenDeletedPost_willThrowException() {
        // given
        givenPostDeletedSoftly();

        // when
        NotAccessibleException exception = assertThrows(NotAccessibleException.class, () -> postController.getDataByUlid(TEST_POST_ULID, MEMBER_BASIC_USER_UUID));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        verifyNoInteractions(postQueryRepository, contentDataProcessorPort);
    }

    @Test
    @DisplayName("작성자가 ULID로 빈 값을 가진 임시저장 게시글 데이터 조회하기")
    void testGetDataByUlid_givenDraftPostAndAuthorWithEmptyValue_willReturnPostDetail() throws IOException {
        // given
        given(postQueryRepository.findPostDetailDataByPostId(any(PostId.class))).willReturn(Optional.of(TEST_DRAFT_POST_DETAIL_DATA_READ_MODEL_WITH_EMPTY_VALUE));
        given(contentDataProcessorPort.extractOriginalFilenameFromFileKey(null)).willReturn(null);

        // when
        PostDetailDataResponse result = postController.getDataByUlid(TEST_POST_ULID, MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isNotNull();
        verify(postQueryRepository).findPostDetailDataByPostId(any(PostId.class));
        verify(contentDataProcessorPort,never()).convertFileSrcToFullFileSrcWithFileKey(any(JsonNode.class));
        verify(contentDataProcessorPort).extractOriginalFilenameFromFileKey(null);
    }

    @Test
    @DisplayName("파일 업로드 Presigned Url 발행")
    void testGetUploadUrls_givenPostFileUploadRequestList_willReturnUrls() {
        // given
        List<PostFileUploadRequest> files = List.of(testImageJpgFileUploadRequest, testVideoMp4FileUploadRequest);
        List<PostFileUploadUrlResponse> urls = List.of(testImageJpgFileUploadUrlResponse, testVideoMp4FileUploadUrlResponse);
        List<String> fileKeys = List.of(TEST_IMAGE_JPG_FILE_KEY,TEST_VIDEO_MP4_FILE_KEY);
        given(contentDataProcessorPort.getMultipleUploadUrls(files)).willReturn(urls);
        willDoNothing().given(pendingFileService).trackPendingFiles(fileKeys);

        // when
        List<PostFileUploadUrlResponse> result = postController.getUploadUrls(files);

        // then
        assertThat(result).isEqualTo(urls);
        verify(contentDataProcessorPort).getMultipleUploadUrls(files);
        verify(pendingFileService).trackPendingFiles(fileKeys);
    }

    @Test
    @DisplayName("게시글 생성 및 발행")
    void testCreatePost_givenPublishedPostRequest_willCreatePost() throws IOException {
        // given
        given(contentDataProcessorPort.generateContentJson(anyString(),anyList(),any(String.class),anyList())).willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, TEST_POST_CONTENT_TEXT_AND_IMAGE_THUMBNAIL_KEY));
        willDoNothing().given(pendingFileService).untrackPendingFiles(anyList());

        // when
        postController.createPost(requestAllTypes, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(contentDataProcessorPort).generateContentJson(anyString(),anyList(),any(String.class),eq(List.of()));
        verify(postRepository).save(argThat(post ->
                post.getPostAuthorId().getValue().equals(MEMBER_BASIC_USER_UUID) &&
                        post.getStatus().isPublished()
        ));
        verify(pendingFileService).untrackPendingFiles(anyList());
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    @DisplayName("게시글 임시저장")
    void testCreatePost_givenDraftPostRequest_willCreateDraftPost() throws IOException {
        // given
        given(contentDataProcessorPort.generateContentJson(anyString(),anyList(),any(String.class),anyList())).willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, TEST_POST_CONTENT_TEXT_AND_IMAGE_THUMBNAIL_KEY));
        willDoNothing().given(pendingFileService).untrackPendingFiles(anyList());

        // when
        postController.createPost(requestAllTypes, false, MEMBER_BASIC_USER_UUID);

        // then
        verify(contentDataProcessorPort).generateContentJson(anyString(),anyList(),any(String.class),eq(List.of()));
        verify(postRepository).save(argThat(post ->
                post.getPostAuthorId().getValue().equals(MEMBER_BASIC_USER_UUID) &&
                        !post.getStatus().isPublished()
        ));
        verify(pendingFileService).untrackPendingFiles(anyList());
    }

    @Test
    @DisplayName("금지된 말을 포함한 게시글 생성 및 발행")
    void testCreatePost_givenPublishedPostRequestWithProhibitedWord_willCreatePost() throws IOException {
        // given
        PostRequest request = new PostRequest(
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_1, "시발 제목", "시발 본문", null, null);
        given(contentDataProcessorPort.generateContentJson(eq("** 본문"), isNull(), isNull(), anyList()))
                .willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, null));
        given(postRepository.save(any(Post.class))).willReturn(PostId.create(TEST_POST_ULID));

        // when
        postController.createPost(request, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).save(argThat(post -> post.getPostContent().getTitle().equals("** 제목")));
        ArgumentCaptor<PostProhibitedWordMatchInspectedEvent> eventCaptor = ArgumentCaptor.forClass(PostProhibitedWordMatchInspectedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getMatches()).isEqualTo(List.of(
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 제목").matches(),
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 본문").matches()));
        assertThat(eventCaptor.getValue().getMatches()).allSatisfy(matches -> assertThat(matches).hasSize(1));
    }

    @Test
    @DisplayName("본문에만 금지된 말을 포함한 게시글 생성 및 발행")
    void testCreatePost_givenPublishedPostRequestWithProhibitedWordOnlyInContentText_willCreatePost() throws IOException {
        // given
        PostRequest request = new PostRequest(
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_1, "제목", "시발 본문", null, null);
        given(contentDataProcessorPort.generateContentJson(eq("** 본문"), isNull(), isNull(), anyList()))
                .willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, null));
        given(postRepository.save(any(Post.class))).willReturn(PostId.create(TEST_POST_ULID));

        // when
        postController.createPost(request, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).save(argThat(post -> post.getPostContent().getTitle().equals("제목")));
        ArgumentCaptor<PostProhibitedWordMatchInspectedEvent> eventCaptor = ArgumentCaptor.forClass(PostProhibitedWordMatchInspectedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getMatches()).isEqualTo(List.of(
                prohibitedWordHolder.inspectAndMaskProhibitedWord("제목").matches(),
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 본문").matches()));
        assertThat(eventCaptor.getValue().isMaskCharacterPresent()).isTrue();
    }

    @Test
    @DisplayName("금지된 말을 포함한 최대 길이 제목의 게시글 생성 및 발행")
    void testCreatePost_givenPublishedPostRequestWithProhibitedWordInMaximumLengthTitle_willCreatePost() throws IOException {
        // given
        PostRequest request = new PostRequest(
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_1, "시발" + "가".repeat(58), "시발 본문", null, null);
        given(contentDataProcessorPort.generateContentJson(eq("** 본문"), isNull(), isNull(), anyList()))
                .willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, null));
        given(postRepository.save(any(Post.class))).willReturn(PostId.create(TEST_POST_ULID));

        // when
        postController.createPost(request, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).save(argThat(post -> post.getPostContent().getTitle().equals("**" + "가".repeat(58))));
    }

    @Test
    @DisplayName("금지된 말을 포함한 게시글 임시저장")
    void testCreatePost_givenDraftPostRequestWithProhibitedWord_willCreateDraftPost() throws IOException {
        // given
        PostRequest request = new PostRequest(
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_1, "시발 제목", "시발 본문", null, null);
        given(contentDataProcessorPort.generateContentJson(eq("** 본문"), isNull(), isNull(), anyList()))
                .willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, null));
        given(postRepository.save(any(Post.class))).willReturn(PostId.create(TEST_POST_ULID));

        // when
        postController.createPost(request, false, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).save(argThat(post -> post.getPostContent().getTitle().equals("** 제목")));
        ArgumentCaptor<PostProhibitedWordMatchInspectedEvent> eventCaptor = ArgumentCaptor.forClass(PostProhibitedWordMatchInspectedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getMatches()).isEqualTo(List.of(
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 제목").matches(),
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 본문").matches()));
        assertThat(eventCaptor.getValue().isMaskCharacterPresent()).isTrue();
    }

    @Test
    @DisplayName("빈 값을 포함하여 게시글 임시저장")
    void testCreatePost_givenDraftPostRequestWithEmptyValue_willCreateDraftPost() throws IOException {
        // when
        postController.createPost(requestWithEmptyValueDraft, false, MEMBER_BASIC_USER_UUID);

        // then
        verify(contentDataProcessorPort,never()).generateContentJson(anyString(),anyList(),any(String.class),anyList());
        verify(postRepository).save(argThat(post ->
                post.getPostAuthorId().getValue().equals(MEMBER_BASIC_USER_UUID) &&
                        !post.getStatus().isPublished()
        ));
        verify(pendingFileService).untrackPendingFiles(anyList());
    }

    @Test
    @DisplayName("게시글 제목과 내용 모두 포함하지 않고 게시글 임시저장 시 예외 발생")
    void testCreatePost_givenDraftPostRequestWithEmptyTitleAndContent_willThrowException() throws IOException {
        // given
        PostRequest invalidInsertRequest = new PostRequest(TEST_COMM_PRIMARY_CATEGORY_ID, null, null, null, null, null);

        // when & then
        assertThrows(EmptyValueException.class, () -> postController.createPost(invalidInsertRequest, false, MEMBER_BASIC_USER_UUID));
        verify(contentDataProcessorPort,never()).generateContentJson(anyString(),anyList(),any(String.class),anyList());
    }

    @Test
    @DisplayName("발행된 게시글 수정")
    void testUpdatePost_givenPublishedUpdateRequest_willUpdatePublishedPost() throws IOException {
        // given
        Post existingPost = createPublishedPost2();
        List<String> oldFileKeys = List.of("key1","key2");
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(existingPost));
        given(contentDataProcessorPort.extractFileKeysFromContent(any(JsonNode.class))).willReturn(oldFileKeys);
        given(contentDataProcessorPort.generateContentJson(anyString(),anyList(),any(String.class),anyList())).willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, TEST_POST_CONTENT_TEXT_AND_IMAGE_THUMBNAIL_KEY));
        willDoNothing().given(pendingFileService).untrackPendingFiles(anyList());
        willDoNothing().given(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);

        // when
        postController.updatePost(TEST_POST_ULID, requestAllTypes, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).getPostByUlid(any(PostId.class));
        verify(contentDataProcessorPort).extractFileKeysFromContent(any(JsonNode.class));
        verify(contentDataProcessorPort).generateContentJson(anyString(),anyList(),any(String.class),eq(oldFileKeys));
        verify(postRepository).update(any(Post.class));
        verify(pendingFileService).untrackPendingFiles(anyList());
        verify(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);
        ArgumentCaptor<PostProhibitedWordMatchInspectedEvent> eventCaptor = ArgumentCaptor.forClass(PostProhibitedWordMatchInspectedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getMatches()).isEqualTo(List.of(List.of(), List.of()));
        assertThat(eventCaptor.getValue().isMaskCharacterPresent()).isFalse();
    }

    @Test
    @DisplayName("임시저장된 게시글 수정하여 발행")
    void testUpdatePost_givenDraftUpdateRequest_willUpdatePublishedPost() throws IOException {
        // given
        Post existingPost = createDraftPost2();
        List<String> oldFileKeys = List.of("key1","key2");
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(existingPost));
        given(contentDataProcessorPort.extractFileKeysFromContent(any(JsonNode.class))).willReturn(oldFileKeys);
        given(contentDataProcessorPort.generateContentJson(anyString(),anyList(),any(String.class),anyList())).willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, TEST_POST_CONTENT_TEXT_AND_IMAGE_THUMBNAIL_KEY));
        willDoNothing().given(pendingFileService).untrackPendingFiles(anyList());
        willDoNothing().given(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);

        // when
        postController.updatePost(TEST_POST_ULID, requestAllTypes, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).getPostByUlid(any(PostId.class));
        verify(contentDataProcessorPort).extractFileKeysFromContent(any(JsonNode.class));
        verify(contentDataProcessorPort).generateContentJson(anyString(),anyList(),any(String.class),eq(oldFileKeys));
        verify(postRepository).update(any(Post.class));
        verify(pendingFileService).untrackPendingFiles(anyList());
        verify(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);
    }

    @Test
    @DisplayName("임시저장된 게시글 수정하여 임시저장")
    void testUpdatePost_givenDraftUpdateRequest_willUpdateDraftPost() throws IOException {
        // given
        Post existingPost = createDraftPost2();
        List<String> oldFileKeys = List.of("key1","key2");
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(existingPost));
        given(contentDataProcessorPort.extractFileKeysFromContent(any(JsonNode.class))).willReturn(oldFileKeys);
        given(contentDataProcessorPort.generateContentJson(anyString(),anyList(),any(String.class),anyList())).willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, TEST_POST_CONTENT_TEXT_AND_IMAGE_THUMBNAIL_KEY));
        willDoNothing().given(pendingFileService).untrackPendingFiles(anyList());
        willDoNothing().given(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);

        // when
        postController.updatePost(TEST_POST_ULID, requestAllTypes, false, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).getPostByUlid(any(PostId.class));
        verify(contentDataProcessorPort).extractFileKeysFromContent(any(JsonNode.class));
        verify(contentDataProcessorPort).generateContentJson(anyString(),anyList(),any(String.class),eq(oldFileKeys));
        verify(postRepository).update(any(Post.class));
        verify(pendingFileService).untrackPendingFiles(anyList());
        verify(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);
    }

    @Test
    @DisplayName("금지된 말을 포함하여 발행된 게시글 수정")
    void testUpdatePost_givenPublishedUpdateRequestWithProhibitedWord_willUpdatePublishedPost() throws IOException {
        // given
        PostRequest request = new PostRequest(
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_1, "시발 제목", "시발 본문", null, null);
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(createPublishedPost2()));
        given(contentDataProcessorPort.generateContentJson(eq("** 본문"), isNull(), isNull(), anyList()))
                .willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, null));

        // when
        postController.updatePost(TEST_POST_ULID, request, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).update(argThat(post -> post.getPostContent().getTitle().equals("** 제목")));
        ArgumentCaptor<PostProhibitedWordMatchInspectedEvent> eventCaptor = ArgumentCaptor.forClass(PostProhibitedWordMatchInspectedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getMatches()).isEqualTo(List.of(
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 제목").matches(),
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 본문").matches()));
    }

    @Test
    @DisplayName("금지된 말을 포함하여 임시저장된 게시글 수정")
    void testUpdatePost_givenDraftUpdateRequestWithProhibitedWord_willUpdateDraftPost() throws IOException {
        // given
        PostRequest request = new PostRequest(
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_1, "시발 제목", "시발 본문", null, null);
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(createDraftPost2()));
        given(contentDataProcessorPort.generateContentJson(eq("** 본문"), isNull(), isNull(), anyList()))
                .willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, null));

        // when
        postController.updatePost(TEST_POST_ULID, request, false, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).update(argThat(post -> post.getPostContent().getTitle().equals("** 제목")));
        ArgumentCaptor<PostProhibitedWordMatchInspectedEvent> eventCaptor = ArgumentCaptor.forClass(PostProhibitedWordMatchInspectedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getMatches()).isEqualTo(List.of(
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 제목").matches(),
                prohibitedWordHolder.inspectAndMaskProhibitedWord("시발 본문").matches()));
        assertThat(eventCaptor.getValue().isMaskCharacterPresent()).isTrue();
    }

    @Test
    @DisplayName("마스크 문자가 남은 임시저장 게시글을 수정하여 발행")
    void testUpdatePost_givenDraftUpdateRequestWithMaskCharacter_willUpdatePublishedPost() throws IOException {
        // given
        PostRequest request = new PostRequest(
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_1, "제목", "** 본문", null, null);
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(createDraftPost2()));
        given(contentDataProcessorPort.generateContentJson(eq("** 본문"), isNull(), isNull(), anyList()))
                .willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, null));

        // when
        postController.updatePost(TEST_POST_ULID, request, true, MEMBER_BASIC_USER_UUID);

        // then
        ArgumentCaptor<PostProhibitedWordMatchInspectedEvent> eventCaptor = ArgumentCaptor.forClass(PostProhibitedWordMatchInspectedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getMatches()).isEqualTo(List.of(List.of(), List.of()));
        assertThat(eventCaptor.getValue().isMaskCharacterPresent()).isTrue();
    }

    @Test
    @DisplayName("기존 파일을 유지하여 게시글 수정")
    void testUpdatePost_givenRequestKeepingExistingFile_willUpdatePost() throws IOException {
        // given
        Post existingPost = createPublishedPost2();
        List<String> oldFileKeys = List.of(TEST_IMAGE_JPG_FILE_KEY, "key1");
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(existingPost));
        given(contentDataProcessorPort.extractFileKeysFromContent(any(JsonNode.class))).willReturn(oldFileKeys);
        given(contentDataProcessorPort.generateContentJson(anyString(),anyList(),any(String.class),anyList())).willReturn(new ContentProcessRecord(TEST_POST_CONTENT_TEXT_AND_IMAGE, TEST_POST_CONTENT_TEXT_AND_IMAGE_THUMBNAIL_KEY));
        willDoNothing().given(pendingFileService).untrackPendingFiles(anyList());
        willDoNothing().given(contentDataProcessorPort).deleteFilesWithFileKeys(anyList());

        // when
        postController.updatePost(TEST_POST_ULID, requestAllTypes, true, MEMBER_BASIC_USER_UUID);

        // then
        verify(contentDataProcessorPort).generateContentJson(anyString(),anyList(),any(String.class),eq(oldFileKeys));
        verify(postRepository).update(any(Post.class));
        verify(pendingFileService).untrackPendingFiles(List.of(TEST_VIDEO_MP4_FILE_KEY));
        verify(contentDataProcessorPort).deleteFilesWithFileKeys(List.of("key1"));
    }

    @Test
    @DisplayName("임시저장된 게시글 수정하여 빈값으로 수정하여 임시저장")
    void testUpdatePost_givenDraftUpdateRequestWithEmptyValue_willUpdateDraftPost() throws IOException {
        // given
        Post existingPost = createDraftPost2();
        List<String> oldFileKeys = List.of("key1","key2");
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(existingPost));
        given(contentDataProcessorPort.extractFileKeysFromContent(any(JsonNode.class))).willReturn(oldFileKeys);
        willDoNothing().given(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);

        // when
        postController.updatePost(TEST_POST_ULID, requestWithEmptyValueDraft, false, MEMBER_BASIC_USER_UUID);

        // then
        verify(postRepository).getPostByUlid(any(PostId.class));
        verify(contentDataProcessorPort).extractFileKeysFromContent(any(JsonNode.class));
        verify(contentDataProcessorPort,never()).generateContentJson(anyString(),anyList(),any(String.class),anyList());
        verify(postRepository).update(any(Post.class));
        verify(pendingFileService).untrackPendingFiles(anyList());
        verify(contentDataProcessorPort).deleteFilesWithFileKeys(oldFileKeys);
    }

    @Test
    @DisplayName("게시글 제목과 내용 모두 포함하지 않고 게시글 임시저장 시 예외 발생")
    void testUpdatePost_givenDraftPostRequestWithEmptyTitleAndContent_willThrowException() throws IOException {
        // given
        Post existingPost = createDraftPost2();
        PostRequest invalidUpdateRequest = new PostRequest(TEST_COMM_PRIMARY_CATEGORY_ID, null, null, null, null, null);
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(existingPost));
        willDoNothing().given(contentDataProcessorPort).deleteFiles(any(JsonNode.class));

        // when & then
        assertThrows(EmptyValueException.class, () -> postController.updatePost(TEST_POST_ULID, invalidUpdateRequest, false, MEMBER_BASIC_USER_UUID));
        verify(contentDataProcessorPort,never()).generateContentJson(anyString(),anyList(),any(String.class),anyList());
    }

    @Test
    @DisplayName("존재하지 않는 게시글 수정 시 예외 반환")
    void testUpdatePost_givenNotFoundPost_willThrowException() {
        // given
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.empty());

        // when
        PostNotFoundException exception = assertThrows(PostNotFoundException.class, () -> postController.updatePost(TEST_POST_ULID, requestAllTypes, true, MEMBER_BASIC_USER_UUID));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.POST_NOT_FOUND);
        verify(postRepository, never()).update(any(Post.class));
    }

    @Test
    @DisplayName("삭제된 게시글의 수정 시 예외 반환")
    void testUpdatePost_givenDeletedPost_willThrowException() {
        // given
        givenPostDeletedSoftly();

        // when
        NotAccessibleException exception = assertThrows(NotAccessibleException.class, () -> postController.updatePost(TEST_POST_ULID, requestAllTypes, true, MEMBER_BASIC_USER_UUID));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        verify(postRepository, never()).update(any(Post.class));
        verifyNoInteractions(contentDataProcessorPort);
    }

    @Test
    @DisplayName("작성자가 아닌 회원이 게시글 수정 시 예외 반환")
    void testUpdatePost_givenNonAuthor_willThrowException() {
        // given
        Post existingPost = createPublishedPost2();
        given(postRepository.getPostByUlid(any(PostId.class))).willReturn(Optional.of(existingPost));

        // when
        PostAccessDeniedException exception = assertThrows(PostAccessDeniedException.class, () -> postController.updatePost(TEST_POST_ULID, requestAllTypes, true, UUID.randomUUID()));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.POST_ACCESS_DENIED);
        verify(postRepository, never()).update(any(Post.class));
    }

    @Test
    @DisplayName("발행된 게시글을 관련 데이터와 파일을 남기고 소프트 삭제하는 활동 수행")
    void testDeletePost_givenPublishedPost_willProcessAction() {
        // given
        given(postRepository.getPostByUlid(testPostId)).willReturn(Optional.of(createPublishedPost2()));

        // when
        postController.deletePost(TEST_POST_ULID, MEMBER_BASIC_USER_UUID);

        // then
        verifyOnlySoftDeletion();
    }

    @Test
    @DisplayName("임시저장 게시글을 관련 데이터와 파일을 남기고 소프트 삭제하는 활동 수행")
    void testDeletePost_givenDraftPost_willProcessAction() {
        // given
        given(postRepository.getPostByUlid(testPostId)).willReturn(Optional.of(createDraftPost2()));

        // when
        postController.deletePost(TEST_POST_ULID, MEMBER_BASIC_USER_UUID);

        // then
        verifyOnlySoftDeletion();
    }

    @Test
    @DisplayName("빈 값이 포함된 임시저장 게시글을 소프트 삭제하는 활동 수행")
    void testDeletePost_givenDraftPostWithEmptyValue_willProcessAction() {
        // given
        given(postRepository.getPostByUlid(testPostId)).willReturn(Optional.of(createDraftPostWithEmptyValue2()));

        // when
        postController.deletePost(TEST_POST_ULID, MEMBER_BASIC_USER_UUID);

        // then
        verifyOnlySoftDeletion();
    }

    @Test
    @DisplayName("작성자가 아닌 회원이 게시글 삭제 시 예외 반환")
    void testDeletePost_givenNonAuthor_willThrowException() {
        // given
        given(postRepository.getPostByUlid(testPostId)).willReturn(Optional.of(createPublishedPost2()));

        // when
        PostAccessDeniedException exception = assertThrows(PostAccessDeniedException.class, () -> postController.deletePost(TEST_POST_ULID, UUID.randomUUID()));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.POST_ACCESS_DENIED);
        verify(postRepository, never()).deleteSoftly(any(PostId.class));
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    @DisplayName("삭제된 게시글의 삭제 시 예외 반환")
    void testDeletePost_givenDeletedPost_willThrowException() {
        // given
        givenPostDeletedSoftly();

        // when
        NotAccessibleException exception = assertThrows(NotAccessibleException.class, () -> postController.deletePost(TEST_POST_ULID, MEMBER_BASIC_USER_UUID));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        verify(postRepository, never()).deleteSoftly(any(PostId.class));
        verifyNoInteractions(applicationEventPublisher);
    }

    private void verifyOnlySoftDeletion() {
        verify(postValidationHelper).validateIfPostIsNotDeletedSoftly(testPostId);
        verify(postRepository).getPostByUlid(testPostId);
        verify(postRepository).deleteSoftly(testPostId);
        verifyNoMoreInteractions(postRepository);
        verifyNoInteractions(contentDataProcessorPort);
        ArgumentCaptor<PostDeleteEvent> eventCaptor = ArgumentCaptor.forClass(PostDeleteEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
    }

    @Test
    @DisplayName("Redis에서 조회수 읽기")
    void testReadViewCount_givenUlidWithRedisCache_willReturnRedisValue() {
        // given
        Long redisViewCount = 150L;

        given(postViewCountRepository.read(any(PostId.class))).willReturn(redisViewCount);

        // when
        Long result = postController.readViewCount(TEST_POST_ULID);

        // then
        assertThat(result).isEqualTo(redisViewCount);
        verify(postViewCountRepository).read(any(PostId.class));
        verify(postRepository, never()).getViewCountByUlid(any(PostId.class));
    }

    @Test
    @DisplayName("Redis에 없다면 DB에서 조회 후 캐싱조회수 읽기")
    void testReadViewCount_givenUlidWithoutRedisCache_willReturnDbValueAndCache() {
        // given
        Long dbViewCount = 100L;

        given(postViewCountRepository.read(any(PostId.class))).willReturn(null);
        given(postRepository.getViewCountByUlid(any(PostId.class))).willReturn(dbViewCount);
        willDoNothing().given(postViewCountRepository).writeIfAbsent(any(PostId.class), eq(dbViewCount));

        // when
        Long result = postController.readViewCount(TEST_POST_ULID);

        // then
        assertThat(result).isEqualTo(dbViewCount);
        verify(postViewCountRepository).read(any(PostId.class));
        verify(postRepository).getViewCountByUlid(any(PostId.class));
        verify(postViewCountRepository).writeIfAbsent(any(PostId.class), eq(dbViewCount));
    }

    @Test
    @DisplayName("삭제된 게시글의 조회수 조회 시 예외 반환")
    void testReadViewCount_givenDeletedPost_willThrowException() {
        // given
        givenPostDeletedSoftly();

        // when
        NotAccessibleException exception = assertThrows(NotAccessibleException.class, () -> postController.readViewCount(TEST_POST_ULID));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        verifyNoInteractions(postViewCountRepository);
    }

    @Test
    @DisplayName("삭제된 게시글의 조회수 증가 시 예외 반환")
    void testIncreaseViewCount_givenDeletedPost_willThrowException() {
        // given
        givenPostDeletedSoftly();

        // when
        NotAccessibleException exception = assertThrows(NotAccessibleException.class, () -> postController.increaseViewCount(TEST_POST_ULID, MEMBER_BASIC_USER_UUID, null));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
        verifyNoInteractions(postViewLockRepository, postViewCountRepository);
    }

    @Test
    @DisplayName("회원일 경우 락 획득 성공 시 조회수 증가")
    void testIncreaseViewCount_givenUlidAndMemberWithoutLock_willIncreasViewCount() {
        // given
        long ttl = 10L;
        Long increasedViewCount = 101L;

        given(postViewLockRepository.lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), eq(ttl))).willReturn(true);
        given(postViewCountRepository.increaseIfPresent(any(PostId.class))).willReturn(increasedViewCount);

        // when
        Long result = postController.increaseViewCount(TEST_POST_ULID, MEMBER_BASIC_USER_UUID,null);

        // then
        assertThat(result).isEqualTo(increasedViewCount);
        verify(postViewLockRepository).lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), eq(ttl));
        verify(postViewCountRepository).increaseIfPresent(any(PostId.class));
        verify(postRepository, never()).getViewCountByUlid(any(PostId.class));
    }

    @Test
    @DisplayName("Redis에 조회수 키가 없는 회원일 경우 락 획득 성공 시 Long 반환")
    void testIncreaseViewCount_givenMemberWithoutLockAndRedisCache_willReturnLong() {
        // given
        long ttl = 10L;
        Long dbViewCount = 100L;
        Long increasedViewCount = 101L;

        given(postViewLockRepository.lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), eq(ttl))).willReturn(true);
        given(postViewCountRepository.increaseIfPresent(any(PostId.class))).willReturn(null);
        given(postRepository.getViewCountByUlid(any(PostId.class))).willReturn(dbViewCount);
        given(postViewCountRepository.increaseFromBase(any(PostId.class), eq(dbViewCount))).willReturn(increasedViewCount);

        // when
        Long result = postController.increaseViewCount(TEST_POST_ULID, MEMBER_BASIC_USER_UUID,null);

        // then
        assertThat(result).isEqualTo(increasedViewCount);
        InOrder inOrder = inOrder(postViewCountRepository);
        inOrder.verify(postViewCountRepository).increaseIfPresent(any(PostId.class));
        inOrder.verify(postViewCountRepository).increaseFromBase(any(PostId.class), eq(dbViewCount));
        verify(postViewCountRepository, never()).writeIfAbsent(any(PostId.class), anyLong());
    }

    @Test
    @DisplayName("Redis에 조회수 키가 없는 회원일 경우 락 획득 실패 시 Long 반환")
    void testIncreaseViewCount_givenMemberWithExistingLockWithoutRedisCache_willReturnLong() {
        // given
        long ttl = 10L;
        Long dbViewCount = 100L;

        given(postViewCountRepository.read(any(PostId.class))).willReturn(null);
        given(postRepository.getViewCountByUlid(any(PostId.class))).willReturn(dbViewCount);
        given(postViewLockRepository.lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), eq(ttl))).willReturn(false);

        // when
        Long result = postController.increaseViewCount(TEST_POST_ULID, MEMBER_BASIC_USER_UUID,null);

        // then
        assertThat(result).isEqualTo(dbViewCount);
        verify(postViewCountRepository).writeIfAbsent(any(PostId.class), eq(dbViewCount));
        verify(postViewCountRepository, never()).increaseIfPresent(any(PostId.class));
    }

    @Test
    @DisplayName("회원일 경우 락 획득 실패 시 기존 조회수 반환")
    void testIncreaseViewCount_givenUlidAndMemberWithExistingLock_willReturnCurrentViewCount() {
        // given
        long ttl = 10L;
        Long currentViewCount = 100L;

        given(postViewLockRepository.lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), eq(ttl)))
                .willReturn(false);
        given(postViewCountRepository.read(any(PostId.class))).willReturn(currentViewCount);

        // when
        Long result = postController.increaseViewCount(TEST_POST_ULID, MEMBER_BASIC_USER_UUID,null);

        // then
        assertThat(result).isEqualTo(currentViewCount);
        verify(postViewLockRepository).lock(any(PostId.class), eq(MEMBER_BASIC_USER_UUID), eq(ttl));
        verify(postViewCountRepository).read(any(PostId.class));
        verify(postViewCountRepository, never()).increaseIfPresent(any(PostId.class));
    }

    @Test
    @DisplayName("비회원일 경우 락 획득 성공 시 조회수 증가")
    void testIncreaseViewCount_givenUlidAndGuestIdWithoutLock_willIncreasViewCount() {
        // given
        long ttl = 10L;
        Long increasedViewCount = 101L;
        UUID guestId = UUID.randomUUID();

        given(postViewLockRepository.lockAnonymous(any(PostId.class), eq(guestId), eq(ttl))).willReturn(true);
        given(postViewCountRepository.increaseIfPresent(any(PostId.class))).willReturn(increasedViewCount);

        // when
        Long result = postController.increaseViewCount(TEST_POST_ULID,null, guestId);

        // then
        assertThat(result).isEqualTo(increasedViewCount);
        verify(postViewLockRepository).lockAnonymous(any(PostId.class), eq(guestId), eq(ttl));
        verify(postViewCountRepository).increaseIfPresent(any(PostId.class));
    }

    @Test
    @DisplayName("비회원일 경우 락 획득 실패 시 기존 조회수 반환")
    void testIncreaseViewCount_givenUlidAndGuestIdWithExistingLock_willReturnCurrentViewCount() {
        // given
        long ttl = 10L;
        Long currentViewCount = 100L;
        UUID guestId = UUID.randomUUID();

        given(postViewLockRepository.lockAnonymous(any(PostId.class), eq(guestId), eq(ttl)))
                .willReturn(false);
        given(postViewCountRepository.read(any(PostId.class))).willReturn(currentViewCount);

        // when
        Long result = postController.increaseViewCount(TEST_POST_ULID,null, guestId);

        // then
        assertThat(result).isEqualTo(currentViewCount);
        verify(postViewLockRepository).lockAnonymous(any(PostId.class), eq(guestId), eq(ttl));
        verify(postViewCountRepository).read(any(PostId.class));
        verify(postViewCountRepository, never()).increaseIfPresent(any(PostId.class));
    }

    @Test
    @DisplayName("회원 ID와 게스트 ID 모두 주어지지 않았을 때 기존 조회수 반환")
    void testIncreaseViewCount_givenUlid_willReturnCurrentViewCount() {
        // given
        Long currentViewCount = 100L;

        given(postViewCountRepository.read(any(PostId.class))).willReturn(currentViewCount);

        // when
        Long result = postController.increaseViewCount(TEST_POST_ULID,null,null);

        // then
        assertThat(result).isEqualTo(currentViewCount);
        verify(postViewCountRepository).read(any(PostId.class));
        verify(postViewCountRepository, never()).increaseIfPresent(any(PostId.class));
    }

    @Test
    @DisplayName("특정 회원의 발행된 게시글 조회")
    void testGetByMemberUuid_givenMemberUuidAndPage_willReturnOffsetPageResponse() throws IOException {
        // given
        int page = 1;
        int size = 5;
        long totalElements = 1;
        Page<PostSummaryReadModel> readModelPage = new PageImpl<>(List.of(TEST_POST_SUMMARY_READ_MODEL), PageRequest.of(0,size),totalElements);

        given(postQueryForMemberRepository.findPublishedByAuthMemberWithOffset(any(PostAuthorId.class), eq(0), eq(size))).willReturn(readModelPage);
        given(contentDataProcessorPort.convertToPreview(any(JsonNode.class),any(String.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);

        // when
        OffsetPageResponse<PostSummaryResponse> result = postController.getByMemberUuid(MEMBER_BASIC_USER_UUID, 0, size);

        // then
        assertThat(result).isNotNull();
        assertThat(result.posts()).hasSize(1);
        assertThat(result.posts().getFirst().ulid()).isEqualTo(TEST_POST_SUMMARY_READ_MODEL.ulid());
        assertThat(result.page()).isEqualTo(page);
        assertThat(result.totalElements()).isEqualTo(totalElements);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.hasNext()).isFalse();
        assertThat(result.hasPrevious()).isFalse();
        verify(postQueryForMemberRepository).findPublishedByAuthMemberWithOffset(any(PostAuthorId.class),eq(0),eq(size));
        verify(contentDataProcessorPort).convertToPreview(any(JsonNode.class),any(String.class));
    }

    @Test
    @DisplayName("특정 회원의 임시저장 게시글 조회")
    void testGetDraftByMemberUuid_givenMemberUuidAndPage_willReturnOffsetPageResponse() throws IOException {
        // given
        int page = 1;
        int size = 5;
        long totalElements = 1;
        Page<DraftPostReadModel> readModelPage = new PageImpl<>(List.of(TEST_DRAFT_POST_READ_MODEL), PageRequest.of(0,size),totalElements);

        given(postQueryForMemberRepository.findDraftByAuthMemberWithOffset(any(PostAuthorId.class), eq(0),eq(size))).willReturn(readModelPage);
        given(contentDataProcessorPort.convertToPreview(any(JsonNode.class),any(String.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);

        // when
        OffsetPageResponse<DraftPostResponse> result = postController.getDraftByMemberUuid(MEMBER_BASIC_USER_UUID, 0, size);

        // then
        assertThat(result).isNotNull();
        assertThat(result.posts()).hasSize(1);
        assertThat(result.posts().getFirst().ulid()).isEqualTo(TEST_DRAFT_POST_READ_MODEL.ulid());
        assertThat(result.page()).isEqualTo(page);
        assertThat(result.totalElements()).isEqualTo(totalElements);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.hasNext()).isFalse();
        assertThat(result.hasPrevious()).isFalse();

        verify(postQueryForMemberRepository).findDraftByAuthMemberWithOffset(any(PostAuthorId.class), eq(0),eq(size));
        verify(contentDataProcessorPort).convertToPreview(any(JsonNode.class),any(String.class));
    }

    @Test
    @DisplayName("최근 본 게시글 목록이 비어있을 때")
    void testGetRecentlyViewByMemberUuid_givenEmptyPostIds_willReturnEmptyPage() {
        // given
        long totalElements = 3L;
        int page = 1;
        int size = 5;

        given(postRecentlyViewRepository.getRecentlyViewPostIds(MEMBER_BASIC_USER_UUID, 0, size)).willReturn(List.of());
        given(postRecentlyViewRepository.getTotalRecentlyViewPosts(MEMBER_BASIC_USER_UUID)).willReturn(totalElements);

        // when
        OffsetPageResponse<PostSummaryResponse> result = postController.getRecentlyViewByMemberUuid(MEMBER_BASIC_USER_UUID, 0, size);

        // then
        assertThat(result.posts()).isEmpty();
        assertThat(result.totalElements()).isEqualTo(totalElements);
        assertThat(result.page()).isEqualTo(page);
        assertThat(result.size()).isEqualTo(size);

        verify(postRecentlyViewRepository).getRecentlyViewPostIds(MEMBER_BASIC_USER_UUID, 0, size);
        verify(postRecentlyViewRepository).getTotalRecentlyViewPosts(MEMBER_BASIC_USER_UUID);
        verify(postQueryForMemberRepository, never()).findByIds(anyList(), any(UUID.class));
    }

    @Test
    @DisplayName("최근 본 게시글 목록이 있을 때")
    void testGetRecentlyViewByMemberUuid_givenPostIds_willReturnPostsPage() throws IOException {
        // given
        List<PostId> postIds = List.of(testPostId, testPostId2);
        long totalElements = 2L;
        int page = 1;
        int size = 5;

        List<PostSummaryReadModel> postModels = List.of(TEST_POST_SUMMARY_READ_MODEL, TEST_POST_SUMMARY_READ_MODEL2);

        given(postRecentlyViewRepository.getRecentlyViewPostIds(MEMBER_BASIC_USER_UUID, 0, size)).willReturn(postIds);
        given(postRecentlyViewRepository.getTotalRecentlyViewPosts(MEMBER_BASIC_USER_UUID)).willReturn(totalElements);
        given(postQueryForMemberRepository.findByIds(postIds, MEMBER_BASIC_USER_UUID)).willReturn(postModels);
        given(contentDataProcessorPort.convertToPreview(TEST_POST_CONTENT, TEST_POST_CONTENT_THUMBNAIL_KEY)).willReturn((ArrayNode) TEST_POST_CONTENT_PREVIEW);

        // when
        OffsetPageResponse<PostSummaryResponse> result = postController.getRecentlyViewByMemberUuid(MEMBER_BASIC_USER_UUID, 0, size);

        // then
        assertThat(result.posts()).hasSize(2);
        assertThat(result.posts()).containsExactly(TEST_POST_SUMMARY_RESPONSE, TEST_POST_SUMMARY_RESPONSE2);
        assertThat(result.totalElements()).isEqualTo(totalElements);
        assertThat(result.page()).isEqualTo(page);
        assertThat(result.size()).isEqualTo(size);

        verify(postRecentlyViewRepository).getRecentlyViewPostIds(MEMBER_BASIC_USER_UUID, 0, size);
        verify(postRecentlyViewRepository).getTotalRecentlyViewPosts(MEMBER_BASIC_USER_UUID);
        verify(postQueryForMemberRepository).findByIds(postIds, MEMBER_BASIC_USER_UUID);
        verify(contentDataProcessorPort,times(2)).convertToPreview(TEST_POST_CONTENT, TEST_POST_CONTENT_THUMBNAIL_KEY);
    }

    @Test
    @DisplayName("특정 회원의 좋아요한 게시글 목록 조회")
    void testGetLikedByMemberUuid_givenMemberUuidAndPage_willReturnOffsetPageResponse() throws IOException {
        // given
        int page = 1;
        int size = 5;
        long totalElements = 1;
        Page<PostSummaryReadModel> readModelPage = new PageImpl<>(List.of(TEST_POST_SUMMARY_READ_MODEL), PageRequest.of(0,size),totalElements);

        given(postQueryForMemberRepository.findLikedByMemberWithOffset(eq(MEMBER_BASIC_USER_UUID), eq(0), eq(size))).willReturn(readModelPage);
        given(contentDataProcessorPort.convertToPreview(any(JsonNode.class),any(String.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);

        // when
        OffsetPageResponse<PostSummaryResponse> result = postController.getLikedByMemberUuid(MEMBER_BASIC_USER_UUID, 0,size);

        // then
        assertThat(result).isNotNull();
        assertThat(result.posts()).hasSize(1);
        assertThat(result.posts().getFirst().ulid()).isEqualTo(TEST_POST_SUMMARY_READ_MODEL.ulid());
        assertThat(result.page()).isEqualTo(page);
        assertThat(result.totalElements()).isEqualTo(totalElements);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.hasNext()).isFalse();
        assertThat(result.hasPrevious()).isFalse();
        verify(postQueryForMemberRepository).findLikedByMemberWithOffset(eq(MEMBER_BASIC_USER_UUID),eq(0),eq(size));
        verify(contentDataProcessorPort).convertToPreview(any(JsonNode.class),any(String.class));
    }

    @Test
    @DisplayName("특정 회원의 북마크한 게시글 목록 조회")
    void testGetBookmarkedByMemberUuid_givenMemberUuidAndPage_willReturnOffsetPageResponse() throws IOException {
        // given
        int page = 1;
        int size = 5;
        long totalElements = 1;
        Page<PostSummaryReadModel> readModelPage = new PageImpl<>(List.of(TEST_POST_SUMMARY_READ_MODEL), PageRequest.of(0,size),totalElements);

        given(postQueryForMemberRepository.findBookmarkedByMemberWithOffset(eq(MEMBER_BASIC_USER_UUID), eq(0), eq(size))).willReturn(readModelPage);
        given(contentDataProcessorPort.convertToPreview(any(JsonNode.class),any(String.class))).willReturn((ArrayNode) TEST_POST_CONTENT_TEXT_AND_IMAGE);

        // when
        OffsetPageResponse<PostSummaryResponse> result = postController.getBookmarkedByMemberUuid(MEMBER_BASIC_USER_UUID, 0,size);

        // then
        assertThat(result).isNotNull();
        assertThat(result.posts()).hasSize(1);
        assertThat(result.posts().getFirst().ulid()).isEqualTo(TEST_POST_SUMMARY_READ_MODEL.ulid());
        assertThat(result.page()).isEqualTo(page);
        assertThat(result.totalElements()).isEqualTo(totalElements);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.hasNext()).isFalse();
        assertThat(result.hasPrevious()).isFalse();
        verify(postQueryForMemberRepository).findBookmarkedByMemberWithOffset(eq(MEMBER_BASIC_USER_UUID),eq(0),eq(size));
        verify(contentDataProcessorPort).convertToPreview(any(JsonNode.class),any(String.class));
    }

}