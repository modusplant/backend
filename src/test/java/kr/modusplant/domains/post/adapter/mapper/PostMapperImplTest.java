package kr.modusplant.domains.post.adapter.mapper;

import kr.modusplant.domains.post.common.util.usecase.model.PostReadModelTestUtils;
import kr.modusplant.domains.post.usecase.port.mapper.PostMapper;
import kr.modusplant.domains.post.usecase.record.PostDetailDataReadModel;
import kr.modusplant.domains.post.usecase.record.PostDetailReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import kr.modusplant.domains.post.usecase.response.DraftPostResponse;
import kr.modusplant.domains.post.usecase.response.PostDetailDataResponse;
import kr.modusplant.domains.post.usecase.response.PostDetailResponse;
import kr.modusplant.domains.post.usecase.response.PostSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.MEMBER_PROFILE_BASIC_USER_IMAGE_URL;
import static kr.modusplant.domains.post.common.constant.PostJsonNodeConstant.TEST_POST_CONTENT;
import static kr.modusplant.domains.post.common.constant.PostJsonNodeConstant.TEST_POST_CONTENT_THUMBNAIL_FILENAME;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostMapperImplTest implements PostReadModelTestUtils {
    private final PostMapper postMapper = new PostMapperImpl();

    @Test
    @DisplayName("toPostDetailResponse로 PostDetailResponse 반환하기")
    void testToPostDetailResponse_givenPostDetailModelAndContentAndViewCount_willReturnPostDetailResponse() {
        // given
        long viewCount = 1L;

        // when
        PostDetailResponse result = postMapper.toPostDetailResponse(TEST_PUBLISHED_POST_DETAIL_READ_MODEL, MEMBER_PROFILE_BASIC_USER_IMAGE_URL ,TEST_POST_CONTENT,viewCount);

        // then
        assertEquals(result.ulid(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.ulid());
        assertEquals(result.primaryCategoryId(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.primaryCategoryId());
        assertEquals(result.primaryCategory(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.primaryCategory());
        assertEquals(result.secondaryCategoryId(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.secondaryCategoryId());
        assertEquals(result.secondaryCategory(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.secondaryCategory());
        assertEquals(result.authorUuid(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.authorUuid());
        assertEquals(result.nickname(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.nickname());
        assertEquals(MEMBER_PROFILE_BASIC_USER_IMAGE_URL, result.authorImageUrl());
        assertEquals(result.likeCount(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.likeCount());
        assertEquals(viewCount, result.viewCount());
        assertEquals(result.title(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.title());
        assertEquals(TEST_POST_CONTENT, result.content());
        assertEquals(result.isPublished(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.isPublished());
        assertEquals(result.publishedAt(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.publishedAt());
        assertEquals(result.editedAt(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.editedAt());
        assertEquals(result.isLiked(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.isLiked());
        assertEquals(result.isBookmarked(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.isBookmarked());
    }

    @Test
    @DisplayName("탈퇴한 저자의 게시글로 저자의 식별자가 없고 닉네임이 대체된 PostDetailResponse 반환하기")
    void testToPostDetailResponse_givenWithdrawnAuthor_willReturnPostDetailResponse() {
        // given
        PostDetailReadModel readModel = new PostDetailReadModel(
                TEST_PUBLISHED_POST_DETAIL_READ_MODEL.ulid(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.primaryCategoryId(),
                TEST_PUBLISHED_POST_DETAIL_READ_MODEL.primaryCategory(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.secondaryCategoryId(),
                TEST_PUBLISHED_POST_DETAIL_READ_MODEL.secondaryCategory(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.authorUuid(),
                null, true, null, TEST_PUBLISHED_POST_DETAIL_READ_MODEL.title(),
                TEST_PUBLISHED_POST_DETAIL_READ_MODEL.content(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.likeCount(),
                TEST_PUBLISHED_POST_DETAIL_READ_MODEL.isPublished(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.publishedAt(),
                TEST_PUBLISHED_POST_DETAIL_READ_MODEL.editedAt(), TEST_PUBLISHED_POST_DETAIL_READ_MODEL.isLiked(),
                TEST_PUBLISHED_POST_DETAIL_READ_MODEL.isBookmarked());

        // when
        PostDetailResponse result = postMapper.toPostDetailResponse(readModel, MEMBER_PROFILE_BASIC_USER_IMAGE_URL, TEST_POST_CONTENT, 1L);

        // then
        assertNull(result.authorUuid());
        assertEquals(WITHDRAWN_MEMBER_DISPLAY_NICKNAME, result.nickname());
        assertTrue(result.isWithdrawn());
        assertNull(result.authorImageUrl());
        assertEquals(result.title(), readModel.title());
        assertEquals(TEST_POST_CONTENT, result.content());
    }

    @Test
    @DisplayName("탈퇴한 저자의 게시글로 저자의 식별자가 없고 닉네임이 대체된 PostDetailDataResponse 반환하기")
    void testToPostDetailDataResponse_givenWithdrawnAuthor_willReturnPostDetailDataResponse() {
        // given
        PostDetailDataReadModel source = TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL;
        PostDetailDataReadModel readModel = new PostDetailDataReadModel(
                source.ulid(), source.primaryCategoryId(), source.primaryCategory(), source.secondaryCategoryId(),
                source.secondaryCategory(), source.authorUuid(), null, true, source.title(), source.content(), source.thumbnailPath(),
                source.isPublished(), source.publishedAt(), source.editedAt());

        // when
        PostDetailDataResponse result = postMapper.toPostDetailDataResponse(readModel, TEST_POST_CONTENT, TEST_POST_CONTENT_THUMBNAIL_FILENAME);

        // then
        assertNull(result.authorUuid());
        assertEquals(WITHDRAWN_MEMBER_DISPLAY_NICKNAME, result.nickname());
        assertTrue(result.isWithdrawn());
    }

    @Test
    @DisplayName("toPostDetailDataResponse PostDetailDataResponse 반환하기")
    void testToPostDetailDataResponse_givenPostDetailModelAndContentAndViewCount_willReturnPostDetailDataDataResponse() {
        // when
        PostDetailDataResponse result = postMapper.toPostDetailDataResponse(TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL ,TEST_POST_CONTENT, TEST_POST_CONTENT_THUMBNAIL_FILENAME);

        // then
        assertEquals(result.ulid(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.ulid());
        assertEquals(result.primaryCategoryId(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.primaryCategoryId());
        assertEquals(result.primaryCategory(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.primaryCategory());
        assertEquals(result.secondaryCategoryId(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.secondaryCategoryId());
        assertEquals(result.secondaryCategory(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.secondaryCategory());
        assertEquals(result.authorUuid(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.authorUuid());
        assertEquals(result.nickname(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.nickname());
        assertEquals(result.title(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.title());
        assertEquals(TEST_POST_CONTENT, result.content());
        assertEquals(TEST_POST_CONTENT_THUMBNAIL_FILENAME, result.thumbnailFilename());
        assertEquals(result.isPublished(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.isPublished());
        assertEquals(result.publishedAt(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.publishedAt());
        assertEquals(result.editedAt(), TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL.editedAt());
    }


    @Test
    @DisplayName("toPostSummaryResponse PostSummaryResponse 반환하기")
    void testToPostSummaryResponse_givenPostSummaryModelAndContent_willReturnPostDetailResponse() {
        // when
        PostSummaryResponse result = postMapper.toPostSummaryResponse(TEST_POST_SUMMARY_READ_MODEL,TEST_POST_CONTENT);

        // then
        assertEquals(result.ulid(),TEST_POST_SUMMARY_READ_MODEL.ulid());
        assertEquals(result.primaryCategory(),TEST_POST_SUMMARY_READ_MODEL.primaryCategory());
        assertEquals(result.secondaryCategory(),TEST_POST_SUMMARY_READ_MODEL.secondaryCategory());
        assertEquals(result.nickname(),TEST_POST_SUMMARY_READ_MODEL.nickname());
        assertEquals(result.title(),TEST_POST_SUMMARY_READ_MODEL.title());
        assertEquals(TEST_POST_CONTENT, result.content());
        assertEquals(result.publishedAt(),TEST_POST_SUMMARY_READ_MODEL.publishedAt());

    }

    @Test
    @DisplayName("탈퇴한 저자의 게시글로 저자의 닉네임이 대체된 PostSummaryResponse 반환하기")
    void testToPostSummaryResponse_givenWithdrawnAuthor_willReturnPostSummaryResponse() {
        // given
        PostSummaryReadModel source = TEST_POST_SUMMARY_READ_MODEL;
        PostSummaryReadModel readModel = new PostSummaryReadModel(
                source.ulid(), source.primaryCategory(), source.secondaryCategory(), null, true,
                source.title(), source.content(), source.thumbnailPath(), source.likeCount(),
                source.publishedAt(), source.commentCount(), source.isLiked(), source.isBookmarked());

        // when
        PostSummaryResponse result = postMapper.toPostSummaryResponse(readModel, TEST_POST_CONTENT);

        // then
        assertEquals(WITHDRAWN_MEMBER_DISPLAY_NICKNAME, result.nickname());
        assertTrue(result.isWithdrawn());
    }

    @Test
    @DisplayName("toDraftPostResponse로 DraftPostResponse 반환하기")
    void testToDraftPostResponse_givenDraftPostReadModelAndContent_willReturnDraftPostResponse() {
        // when
        DraftPostResponse result = postMapper.toDraftPostResponse(TEST_DRAFT_POST_READ_MODEL,TEST_POST_CONTENT);

        // then
        assertEquals(result.ulid(),TEST_DRAFT_POST_READ_MODEL.ulid());
        assertEquals(result.primaryCategory(),TEST_DRAFT_POST_READ_MODEL.primaryCategory());
        assertEquals(result.secondaryCategory(),TEST_DRAFT_POST_READ_MODEL.secondaryCategory());
        assertEquals(result.title(),TEST_DRAFT_POST_READ_MODEL.title());
        assertEquals(TEST_POST_CONTENT, result.content());
        assertEquals(result.editedAt(), TEST_DRAFT_POST_READ_MODEL.editedAt());
    }


}