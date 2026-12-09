package kr.modusplant.domains.comment.domain.vo;

import kr.modusplant.domains.comment.common.util.domain.vo.CommentViewerIdTestUtils;
import kr.modusplant.domains.comment.domain.vo.nullobject.EmptyCommentViewerId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CommentViewerIdTest implements CommentViewerIdTestUtils {

    @Test
    @DisplayName("유효한 UUID로 조회자 id 생성 시 CommentViewerId 반환")
    void testCreate_givenValidUuid_willReturnCommentViewerId() {
        // when
        CommentViewerId result = CommentViewerId.create(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isNotInstanceOf(EmptyCommentViewerId.class);
        assertThat(result.getValue()).isEqualTo(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("null인 UUID로 조회자 id 생성 시 EmptyCommentViewerId 반환")
    void testCreate_givenNull_willReturnEmptyCommentViewerId() {
        // when
        CommentViewerId result = CommentViewerId.create(null);

        // then
        assertThat(result).isSameAs(EmptyCommentViewerId.create());
    }

    @Test
    @DisplayName("같은 UUID의 조회자 id에 대한 equals 호출")
    void testEquals_givenSameUuid_willReturnTrue() {
        assertEquals(testCommentViewerId, CommentViewerId.create(MEMBER_BASIC_USER_UUID));
    }

    @Test
    @DisplayName("다른 UUID의 조회자 id에 대한 equals 호출")
    void testEquals_givenDifferentUuid_willReturnFalse() {
        assertNotEquals(testCommentViewerId, CommentViewerId.create(UUID.randomUUID()));
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스에 대한 equals 호출")
    void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
        //noinspection AssertBetweenInconvertibleTypes
        assertNotEquals(testCommentViewerId, MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("같은 UUID의 조회자 id에 대한 hashcode 동일성 보장")
    void testHashCode_givenSameUuid_willReturnSameHashCode() {
        assertEquals(testCommentViewerId.hashCode(), CommentViewerId.create(MEMBER_BASIC_USER_UUID).hashCode());
    }
}
