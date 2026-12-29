package kr.modusplant.domains.comment.framework.inbound.web.cache;

import kr.modusplant.domains.comment.adapter.helper.CommentValidationHelper;
import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;
import kr.modusplant.domains.comment.framework.inbound.web.cache.model.CommentCacheData;
import kr.modusplant.domains.comment.usecase.port.repository.CommentQueryRepository;
import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.domains.member.domain.vo.MemberId;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.shared.exception.NotAccessibleException;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PAGE_SIZE;
import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

class CommentCacheServiceTest {

    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final CommentQueryRepository commentQueryRepository = Mockito.mock(CommentQueryRepository.class);
    private final CommentValidationHelper commentValidationHelper = Mockito.mock(CommentValidationHelper.class);
    private final PasswordEncoder passwordEncoder = Mockito.mock(PasswordEncoder.class);
    private final CommentCacheService service = new CommentCacheService(
            postJpaRepository, memberJpaRepository, commentQueryRepository, commentValidationHelper, passwordEncoder);

    private final ParentPostId testParentPostId = ParentPostId.create(TEST_POST_ULID);
    private final MemberId testMemberId = MemberId.fromUuid(MEMBER_BASIC_USER_UUID);
    private final CommentAuthorId testCommentAuthorId = CommentAuthorId.fromUuid(MEMBER_BASIC_USER_UUID);

    private final PostEntity postEntity = Mockito.mock(PostEntity.class);
    private final LocalDateTime postCreatedAt = LocalDateTime.of(2025, 6, 1, 12, 0, 0);
    private final String expectedETagSource = TEST_POST_ULID + LocalDateTime.MIN + LocalDateTime.MIN + "|null|null";

    private void givenPostFoundWithNoCommentActivity() {
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.of(postEntity));
        given(postEntity.getCreatedAt()).willReturn(postCreatedAt);
        given(postEntity.getUlid()).willReturn(TEST_POST_ULID);
        given(commentQueryRepository.findLatestUpdatedAtByPost(testParentPostId)).willReturn(Optional.empty());
    }

    @Test
    @DisplayName("존재하지 않는 postUlid로 캐시 데이터 조회 시 예외 반환")
    void testGetCacheDataByPost_givenNonExistentPost_willThrowException() {
        // given
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException ex = assertThrows(NotFoundEntityException.class,
                () -> service.getCacheData(null, null, testParentPostId, null, null));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_POST);
        assertThat(ex.getEntityName()).isEqualTo("post");
    }

    @Test
    @DisplayName("삭제된 게시글로 캐시 데이터 조회 시 예외 반환")
    void testGetCacheDataByPost_givenDeletedPost_willThrowException() {
        // given
        givenPostFoundWithNoCommentActivity();
        willThrow(new NotAccessibleException(PostErrorCode.SOFTLY_DELETED_POST, "parentPost", TEST_POST_ULID))
                .given(commentValidationHelper).validateIfParentPostIsNotDeleted(testParentPostId);

        // when
        NotAccessibleException ex = assertThrows(NotAccessibleException.class,
                () -> service.getCacheData(null, null, testParentPostId, null, null));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(PostErrorCode.SOFTLY_DELETED_POST);
    }

    @Test
    @DisplayName("If-None-Match 헤더가 없으면 캐시 불가능한 결과 반환")
    void testGetCacheDataByPost_givenNoIfNoneMatch_willReturnNotCacheable() {
        // given
        givenPostFoundWithNoCommentActivity();
        given(passwordEncoder.encode(expectedETagSource)).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData(null, null, testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isFalse();
        assertThat(result.entityTag()).isEqualTo("encoded-tag");
        assertThat(result.lastModifiedAt()).isEqualTo(postCreatedAt);
    }

    @Test
    @DisplayName("If-None-Match의 ETag가 일치하지 않으면 캐시 불가능한 결과 반환")
    void testGetCacheDataByPost_givenNonMatchingETag_willReturnNotCacheable() {
        // given
        givenPostFoundWithNoCommentActivity();
        given(passwordEncoder.matches(expectedETagSource, "abc123")).willReturn(false);
        given(passwordEncoder.encode(expectedETagSource)).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData("\"abc123\"", null, testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isFalse();
    }

    @Test
    @DisplayName("ETag가 일치하고 If-Modified-Since가 없으면 캐시 가능한 결과 반환")
    void testGetCacheDataByPost_givenMatchingETagAndNoIfModifiedSince_willReturnCacheable() {
        // given
        givenPostFoundWithNoCommentActivity();
        given(passwordEncoder.matches(expectedETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.encode(expectedETagSource)).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData("\"abc123\"", null, testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isTrue();
    }

    @Test
    @DisplayName("ETag가 일치하고 If-Modified-Since가 마지막 변경 이전이면 캐시 불가능한 결과 반환")
    void testGetCacheDataByPost_givenMatchingETagAndIfModifiedSinceBeforeLastModified_willReturnNotCacheable() {
        // given
        givenPostFoundWithNoCommentActivity();
        given(passwordEncoder.matches(expectedETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.encode(expectedETagSource)).willReturn("encoded-tag");

        // when: GMT 00:00 -> Asia/Seoul 09:00, before postCreatedAt(12:00)
        CommentCacheData result = service.getCacheData("\"abc123\"", "Sun, 01 Jun 2025 00:00:00 GMT", testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isFalse();
    }

    @Test
    @DisplayName("ETag가 일치하고 If-Modified-Since가 마지막 변경 이후이면 캐시 가능한 결과 반환")
    void testGetCacheDataByPost_givenMatchingETagAndIfModifiedSinceAfterLastModified_willReturnCacheable() {
        // given
        givenPostFoundWithNoCommentActivity();
        given(passwordEncoder.matches(expectedETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.encode(expectedETagSource)).willReturn("encoded-tag");

        // when: GMT 04:00 -> Asia/Seoul 13:00, after postCreatedAt(12:00)
        CommentCacheData result = service.getCacheData("\"abc123\"", "Sun, 01 Jun 2025 04:00:00 GMT", testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isTrue();
    }

    @Test
    @DisplayName("게시글 생성 시각보다 댓글의 최신 변경 시각이 더 최근이면 그 시각을 기준으로 함")
    void testGetCacheDataByPost_givenLatestCommentActivityAfterPost_willUseCommentTimestamp() {
        // given
        LocalDateTime latestCommentUpdatedAt = postCreatedAt.plusDays(1).plusNanos(123_456_789);
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.of(postEntity));
        given(postEntity.getCreatedAt()).willReturn(postCreatedAt);
        given(postEntity.getUlid()).willReturn(TEST_POST_ULID);
        given(commentQueryRepository.findLatestUpdatedAtByPost(testParentPostId)).willReturn(Optional.of(latestCommentUpdatedAt));
        given(passwordEncoder.encode(TEST_POST_ULID + latestCommentUpdatedAt + LocalDateTime.MIN + "|null|null")).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData(null, null, testParentPostId, null, null);

        // then
        assertThat(result.lastModifiedAt()).isEqualTo(latestCommentUpdatedAt.truncatedTo(ChronoUnit.SECONDS));
    }

    @Test
    @DisplayName("ETag가 일치하고 If-Modified-Since가 초 단위로 절삭된 댓글의 최신 변경 시각과 같으면 캐시 가능한 결과 반환")
    void testGetCacheDataByPost_givenIfModifiedSinceEqualToTruncatedCommentTimestamp_willReturnCacheable() {
        // given
        LocalDateTime latestCommentUpdatedAt = postCreatedAt.plusDays(1).plusNanos(123_456_789);
        String ETagSource = TEST_POST_ULID + latestCommentUpdatedAt + LocalDateTime.MIN + "|null|null";
        given(postJpaRepository.findByUlid(TEST_POST_ULID)).willReturn(Optional.of(postEntity));
        given(postEntity.getCreatedAt()).willReturn(postCreatedAt);
        given(postEntity.getUlid()).willReturn(TEST_POST_ULID);
        given(commentQueryRepository.findLatestUpdatedAtByPost(testParentPostId)).willReturn(Optional.of(latestCommentUpdatedAt));
        given(passwordEncoder.matches(ETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.encode(ETagSource)).willReturn("encoded-tag");

        // when: GMT 03:00 -> Asia/Seoul 12:00, same second as latestCommentUpdatedAt(2025-06-02 12:00:00.123456789)
        CommentCacheData result = service.getCacheData(
                "\"abc123\"", "Mon, 02 Jun 2025 03:00:00 GMT", testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isTrue();
    }

    @Test
    @DisplayName("댓글이 바뀌지 않고 게시글만 수정되면 캐시 가능한 결과 반환")
    void testGetCacheDataByPost_givenPostUpdatedWithoutCommentActivity_willReturnCacheable() {
        // given
        givenPostFoundWithNoCommentActivity();
        given(postEntity.getUpdatedAt()).willReturn(postCreatedAt.plusDays(1));
        given(postEntity.getETagSource()).willReturn(TEST_POST_ULID + "-1");
        given(passwordEncoder.matches(expectedETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.encode(expectedETagSource)).willReturn("encoded-tag");

        // when: GMT 03:00 -> Asia/Seoul 12:00, same as postCreatedAt
        CommentCacheData result = service.getCacheData("\"abc123\"", "Sun, 01 Jun 2025 03:00:00 GMT", testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isTrue();
        assertThat(result.lastModifiedAt()).isEqualTo(postCreatedAt);
    }

    @Test
    @DisplayName("댓글 저자가 탈퇴하기 전의 ETag로 postUlid 기반 캐시 데이터 조회 시 탈퇴 시각을 기준으로 한 캐시 불가능한 결과 반환")
    void testGetCacheDataByPost_givenETagBeforeAuthorWithdrawal_willReturnNotCacheable() {
        // given
        LocalDateTime latestAuthorWithdrawnAt = postCreatedAt.plusDays(1).plusNanos(123_456_789);
        String withdrawalETagSource = TEST_POST_ULID + LocalDateTime.MIN + latestAuthorWithdrawnAt + "|null|null";
        givenPostFoundWithNoCommentActivity();
        given(commentQueryRepository.findLatestAuthorWithdrawnAtByPost(testParentPostId))
                .willReturn(Optional.of(latestAuthorWithdrawnAt));
        given(passwordEncoder.matches(expectedETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.matches(withdrawalETagSource, "abc123")).willReturn(false);
        given(passwordEncoder.encode(withdrawalETagSource)).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData("\"abc123\"", null, testParentPostId, null, null);

        // then
        assertThat(result.isCacheable()).isFalse();
        assertThat(result.entityTag()).isEqualTo("encoded-tag");
        assertThat(result.lastModifiedAt()).isEqualTo(latestAuthorWithdrawnAt.truncatedTo(ChronoUnit.SECONDS));
    }

    @Test
    @DisplayName("다른 페이지의 ETag로 postUlid 기반 캐시 데이터 조회 시 캐시 불가능한 결과 반환")
    void testGetCacheDataByPost_givenETagOfOtherPage_willReturnNotCacheable() {
        // given
        String pageETagSource = TEST_POST_ULID + LocalDateTime.MIN + LocalDateTime.MIN
                + "|" + TEST_COMMENT_PATH + "|" + TEST_COMMENT_PAGE_SIZE;
        givenPostFoundWithNoCommentActivity();
        given(passwordEncoder.matches(expectedETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.matches(pageETagSource, "abc123")).willReturn(false);
        given(passwordEncoder.encode(pageETagSource)).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData(
                "\"abc123\"", null, testParentPostId, TEST_COMMENT_PATH, TEST_COMMENT_PAGE_SIZE);

        // then
        assertThat(result.isCacheable()).isFalse();
        assertThat(result.entityTag()).isEqualTo("encoded-tag");
    }

    @Test
    @DisplayName("존재하지 않는 memberUuid로 캐시 데이터 조회 시 예외 반환")
    void testGetCacheDataByMember_givenNonExistentMember_willThrowException() {
        // given
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.empty());

        // when
        NotFoundEntityException ex = assertThrows(NotFoundEntityException.class,
                () -> service.getCacheData(null, null, testMemberId, 1, 8));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(MemberErrorCode.NOT_FOUND_MEMBER);
        assertThat(ex.getEntityName()).isEqualTo("member");
    }

    @Test
    @DisplayName("유효한 memberUuid로 캐시 데이터 조회 성공")
    void testGetCacheDataByMember_givenValidMember_willReturnCacheData() {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        String memberEtagSource = "member-etag-source";
        LocalDateTime memberLastModifiedAt = LocalDateTime.of(2025, 7, 1, 0, 0, 0);
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(memberEntity.getETagSource()).willReturn(memberEtagSource);
        given(commentQueryRepository.findLatestUpdatedAtByAuthor(testCommentAuthorId)).willReturn(Optional.empty());
        given(memberEntity.getLastModifiedAtAsTruncatedToSeconds()).willReturn(memberLastModifiedAt);
        given(passwordEncoder.encode(memberEtagSource + LocalDateTime.MIN + "|1|8")).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData(null, null, testMemberId, 1, 8);

        // then
        assertThat(result.isCacheable()).isFalse();
        assertThat(result.entityTag()).isEqualTo("encoded-tag");
        assertThat(result.lastModifiedAt()).isEqualTo(memberLastModifiedAt);
    }

    @Test
    @DisplayName("member 변경 시각보다 작성자 댓글의 최신 변경 시각이 더 최근이면 그 시각을 기준으로 함")
    void testGetCacheDataByMember_givenLatestCommentActivityAfterMember_willUseCommentTimestamp() {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        String memberEtagSource = "member-etag-source";
        LocalDateTime memberLastModifiedAt = LocalDateTime.of(2025, 7, 1, 0, 0, 0);
        LocalDateTime latestCommentUpdatedAt = memberLastModifiedAt.plusDays(1).plusNanos(123_456_789);
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(memberEntity.getETagSource()).willReturn(memberEtagSource);
        given(memberEntity.getLastModifiedAtAsTruncatedToSeconds()).willReturn(memberLastModifiedAt);
        given(commentQueryRepository.findLatestUpdatedAtByAuthor(testCommentAuthorId)).willReturn(Optional.of(latestCommentUpdatedAt));
        given(passwordEncoder.encode(memberEtagSource + latestCommentUpdatedAt + "|1|8")).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData(null, null, testMemberId, 1, 8);

        // then
        assertThat(result.lastModifiedAt()).isEqualTo(latestCommentUpdatedAt.truncatedTo(ChronoUnit.SECONDS));
        assertThat(result.entityTag()).isEqualTo("encoded-tag");
    }

    @Test
    @DisplayName("ETag가 일치하고 If-Modified-Since가 초 단위로 절삭된 작성자 댓글의 최신 변경 시각과 같으면 캐시 가능한 결과 반환")
    void testGetCacheDataByMember_givenIfModifiedSinceEqualToTruncatedCommentTimestamp_willReturnCacheable() {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        String memberEtagSource = "member-etag-source";
        LocalDateTime memberLastModifiedAt = LocalDateTime.of(2025, 7, 1, 0, 0, 0);
        LocalDateTime latestCommentUpdatedAt = memberLastModifiedAt.plusDays(1).plusNanos(123_456_789);
        String ETagSource = memberEtagSource + latestCommentUpdatedAt + "|1|8";
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(memberEntity.getETagSource()).willReturn(memberEtagSource);
        given(memberEntity.getLastModifiedAtAsTruncatedToSeconds()).willReturn(memberLastModifiedAt);
        given(commentQueryRepository.findLatestUpdatedAtByAuthor(testCommentAuthorId)).willReturn(Optional.of(latestCommentUpdatedAt));
        given(passwordEncoder.matches(ETagSource, "abc123")).willReturn(true);
        given(passwordEncoder.encode(ETagSource)).willReturn("encoded-tag");

        // when: GMT 15:00 -> Asia/Seoul 00:00 next day, same second as latestCommentUpdatedAt(2025-07-02 00:00:00.123456789)
        CommentCacheData result = service.getCacheData(
                "\"abc123\"", "Tue, 01 Jul 2025 15:00:00 GMT", testMemberId, 1, 8);

        // then
        assertThat(result.isCacheable()).isTrue();
    }

    @Test
    @DisplayName("다른 페이지의 ETag로 memberUuid 기반 캐시 데이터 조회 시 캐시 불가능한 결과 반환")
    void testGetCacheDataByMember_givenETagOfOtherPage_willReturnNotCacheable() {
        // given
        MemberEntity memberEntity = Mockito.mock(MemberEntity.class);
        String memberEtagSource = "member-etag-source";
        given(memberJpaRepository.findByUuid(MEMBER_BASIC_USER_UUID)).willReturn(Optional.of(memberEntity));
        given(memberEntity.getETagSource()).willReturn(memberEtagSource);
        given(commentQueryRepository.findLatestUpdatedAtByAuthor(testCommentAuthorId)).willReturn(Optional.empty());
        given(memberEntity.getLastModifiedAtAsTruncatedToSeconds()).willReturn(LocalDateTime.of(2025, 7, 1, 0, 0, 0));
        given(passwordEncoder.matches(memberEtagSource + LocalDateTime.MIN + "|1|8", "abc123")).willReturn(true);
        given(passwordEncoder.matches(memberEtagSource + LocalDateTime.MIN + "|2|8", "abc123")).willReturn(false);
        given(passwordEncoder.encode(memberEtagSource + LocalDateTime.MIN + "|2|8")).willReturn("encoded-tag");

        // when
        CommentCacheData result = service.getCacheData("\"abc123\"", null, testMemberId, 2, 8);

        // then
        assertThat(result.isCacheable()).isFalse();
        assertThat(result.entityTag()).isEqualTo("encoded-tag");
    }
}
