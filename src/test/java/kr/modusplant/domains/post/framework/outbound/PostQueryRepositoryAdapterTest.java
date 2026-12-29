package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.post.common.util.domain.vo.PrimaryCategoryIdTestUtils;
import kr.modusplant.domains.post.common.util.domain.vo.SecondaryCategoryIdTestUtils;
import kr.modusplant.domains.post.common.util.usecase.model.PostReadModelTestUtils;
import kr.modusplant.domains.post.framework.outbound.jooq.repository.PostQueryJooqRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class PostQueryRepositoryAdapterTest implements PostIdTestUtils, PrimaryCategoryIdTestUtils, SecondaryCategoryIdTestUtils, PostReadModelTestUtils {
    private final PostQueryJooqRepository postQueryJooqRepository = Mockito.mock(PostQueryJooqRepository.class);
    private final PostQueryRepositoryAdapter postQueryRepositoryAdapter =
            new PostQueryRepositoryAdapter(postQueryJooqRepository);

    @Test
    @DisplayName("카테고리와 커서로 List 반환")
    void testFindByCategoryWithCursor_givenCategoriesAndCursor_willReturnList() {
        // given
        given(postQueryJooqRepository.findByCategoryWithCursor(
                testPrimaryCategoryId.getValue(), List.of(testSecondaryCategoryId.getValue()),
                MEMBER_BASIC_USER_UUID, TEST_POST_ULID, 10)).willReturn(List.of(TEST_POST_SUMMARY_READ_MODEL));

        // when & then
        assertThat(postQueryRepositoryAdapter.findByCategoryWithCursor(
                testPrimaryCategoryId, List.of(testSecondaryCategoryId),
                MEMBER_BASIC_USER_UUID, testPostId, 10)).containsExactly(TEST_POST_SUMMARY_READ_MODEL);
    }

    @Test
    @DisplayName("카테고리와 커서 없이 List 반환")
    void testFindByCategoryWithCursor_givenNullCategoriesAndNullCursor_willReturnList() {
        // given
        given(postQueryJooqRepository.findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, null, 10))
                .willReturn(List.of(TEST_POST_SUMMARY_READ_MODEL));

        // when & then
        assertThat(postQueryRepositoryAdapter.findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, null, 10))
                .containsExactly(TEST_POST_SUMMARY_READ_MODEL);
    }

    @Test
    @DisplayName("게시글 식별자로 상세 조회 시 Optional 반환")
    void testFindPostDetailByPostId_givenPostId_willReturnOptional() {
        // given
        given(postQueryJooqRepository.findPostDetailByPostUlid(testPostId.getValue(), MEMBER_BASIC_USER_UUID))
                .willReturn(Optional.of(TEST_PUBLISHED_POST_DETAIL_READ_MODEL));

        // when & then
        assertThat(postQueryRepositoryAdapter.findPostDetailByPostId(testPostId, MEMBER_BASIC_USER_UUID)).contains(TEST_PUBLISHED_POST_DETAIL_READ_MODEL);
    }

    @Test
    @DisplayName("게시글 식별자로 상세 데이터 조회 시 Optional 반환")
    void testFindPostDetailDataByPostId_givenPostId_willReturnOptional() {
        // given
        given(postQueryJooqRepository.findPostDetailDataByPostUlid(testPostId.getValue()))
                .willReturn(Optional.of(TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL));

        // when & then
        assertThat(postQueryRepositoryAdapter.findPostDetailDataByPostId(testPostId)).contains(TEST_PUBLISHED_POST_DETAIL_DATA_READ_MODEL);
    }
}
