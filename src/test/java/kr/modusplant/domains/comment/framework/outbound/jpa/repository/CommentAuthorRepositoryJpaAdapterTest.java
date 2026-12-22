package kr.modusplant.domains.comment.framework.outbound.jpa.repository;

import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class CommentAuthorRepositoryJpaAdapterTest implements CommentAuthorIdTestUtils {
    private final MemberJpaRepository memberRepository = Mockito.mock(MemberJpaRepository.class);
    private final CommentAuthorRepositoryJpaAdapter commentAuthorRepositoryJpaAdapter =
            new CommentAuthorRepositoryJpaAdapter(memberRepository);

    @Test
    @DisplayName("존재하는 작성자 여부 확인 시 true 반환")
    void testIsExists_givenExistingAuthor_willReturnTrue() {
        // given
        given(memberRepository.existsById(testCommentAuthorId.getValue())).willReturn(true);

        // when
        boolean result = commentAuthorRepositoryJpaAdapter.isExists(testCommentAuthorId);

        // then
        assertThat(result).isTrue();
        verify(memberRepository).existsById(testCommentAuthorId.getValue());
    }

    @Test
    @DisplayName("존재하지 않는 작성자 여부 확인 시 false 반환")
    void testIsExists_givenNonExistentAuthor_willReturnFalse() {
        // given
        given(memberRepository.existsById(testCommentAuthorId.getValue())).willReturn(false);

        // when
        boolean result = commentAuthorRepositoryJpaAdapter.isExists(testCommentAuthorId);

        // then
        assertThat(result).isFalse();
        verify(memberRepository).existsById(testCommentAuthorId.getValue());
    }
}
