package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.post.common.util.domain.vo.AuthorIdTestUtils;
import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.post.common.util.usecase.model.PostReadModelTestUtils;
import kr.modusplant.domains.post.framework.outbound.jooq.repository.PostQueryForMemberJooqRepository;
import kr.modusplant.domains.post.usecase.record.DraftPostReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

class PostQueryForMemberRepositoryAdapterTest implements AuthorIdTestUtils, PostIdTestUtils, PostReadModelTestUtils {
    private final PostQueryForMemberJooqRepository postQueryForMemberJooqRepository = Mockito.mock(PostQueryForMemberJooqRepository.class);
    private final PostQueryForMemberRepositoryAdapter postQueryForMemberRepositoryAdapter =
            new PostQueryForMemberRepositoryAdapter(postQueryForMemberJooqRepository);

    @Test
    @DisplayName("작성자로 발행된 게시글 조회 시 Page 반환")
    void testFindPublishedByAuthMemberWithOffset_givenAuthor_willReturnPage() {
        // given
        Page<PostSummaryReadModel> page = new PageImpl<>(List.of(TEST_POST_SUMMARY_READ_MODEL));
        given(postQueryForMemberJooqRepository.findPublishedByAuthMemberWithOffset(testPostAuthorId.getValue(), 0, 10)).willReturn(page);

        // when & then
        assertThat(postQueryForMemberRepositoryAdapter.findPublishedByAuthMemberWithOffset(testPostAuthorId, 0, 10)).isEqualTo(page);
    }

    @Test
    @DisplayName("작성자로 임시저장 게시글 조회 시 Page 반환")
    void testFindDraftByAuthMemberWithOffset_givenAuthor_willReturnPage() {
        // given
        Page<DraftPostReadModel> page = new PageImpl<>(List.of(TEST_DRAFT_POST_READ_MODEL));
        given(postQueryForMemberJooqRepository.findDraftByAuthMemberWithOffset(testPostAuthorId.getValue(), 0, 10)).willReturn(page);

        // when & then
        assertThat(postQueryForMemberRepositoryAdapter.findDraftByAuthMemberWithOffset(testPostAuthorId, 0, 10)).isEqualTo(page);
    }

    @Test
    @DisplayName("게시글 식별자 목록으로 List 반환")
    void testFindByIds_givenPostIds_willReturnList() {
        // given
        given(postQueryForMemberJooqRepository.findByPostUlids(
                List.of(testPostId2.getValue(), testPostId.getValue()), MEMBER_BASIC_USER_UUID))
                .willReturn(List.of(TEST_POST_SUMMARY_READ_MODEL2, TEST_POST_SUMMARY_READ_MODEL));

        // when & then
        assertThat(postQueryForMemberRepositoryAdapter.findByIds(List.of(testPostId2, testPostId), MEMBER_BASIC_USER_UUID))
                .containsExactly(TEST_POST_SUMMARY_READ_MODEL2, TEST_POST_SUMMARY_READ_MODEL);
    }

    @Test
    @DisplayName("null인 게시글 식별자 목록으로 List 반환")
    void testFindByIds_givenNullPostIds_willReturnList() {
        // when
        List<PostSummaryReadModel> result = postQueryForMemberRepositoryAdapter.findByIds(null, MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(postQueryForMemberJooqRepository);
    }

    @Test
    @DisplayName("회원 식별자로 좋아요한 게시글 조회 시 Page 반환")
    void testFindLikedByMemberWithOffset_givenMemberId_willReturnPage() {
        // given
        Page<PostSummaryReadModel> page = new PageImpl<>(List.of(TEST_POST_SUMMARY_READ_MODEL));
        given(postQueryForMemberJooqRepository.findLikedByMemberWithOffset(MEMBER_BASIC_USER_UUID, 0, 10)).willReturn(page);

        // when & then
        assertThat(postQueryForMemberRepositoryAdapter.findLikedByMemberWithOffset(MEMBER_BASIC_USER_UUID, 0, 10)).isEqualTo(page);
    }

    @Test
    @DisplayName("회원 식별자로 북마크한 게시글 조회 시 Page 반환")
    void testFindBookmarkedByMemberWithOffset_givenMemberId_willReturnPage() {
        // given
        Page<PostSummaryReadModel> page = new PageImpl<>(List.of(TEST_POST_SUMMARY_READ_MODEL));
        given(postQueryForMemberJooqRepository.findBookmarkedByMemberWithOffset(MEMBER_BASIC_USER_UUID, 0, 10)).willReturn(page);

        // when & then
        assertThat(postQueryForMemberRepositoryAdapter.findBookmarkedByMemberWithOffset(MEMBER_BASIC_USER_UUID, 0, 10)).isEqualTo(page);
    }
}
