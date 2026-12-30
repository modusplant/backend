package kr.modusplant.domains.comment.framework.outbound.jpa.entity;

import kr.modusplant.domains.comment.common.util.framework.outbound.jpa.entity.CommentEntityTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PrimaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.SecondaryCategoryEntity;
import kr.modusplant.infrastructure.context.RepositoryOnlyContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@RepositoryOnlyContext
public class CommentEntityTest implements CommentEntityTestUtils {

    private final TestEntityManager entityManager;
    private CommentEntity commentEntity;

    @Autowired
    CommentEntityTest(TestEntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @BeforeEach
    public void beforeEach() {
        PrimaryCategoryEntity primaryCategoryEntity = createPrimaryCategoryEntityWithId();
        MemberEntity memberEntity = createMemberBasicUserEntityWithUuid();
        commentEntity = createCommentEntityBuilder()
                .post(
                        createPublishedPostEntityBuilder()
                                .primaryCategory(primaryCategoryEntity)
                                .secondaryCategory(
                                        createSecondaryCategoryEntityBuilderWithId()
                                                .primaryCategory(primaryCategoryEntity)
                                                .build()
                                )
                                .authMember(memberEntity)
                                .build()
                )
                .authMember(memberEntity).build();
    }

    @DisplayName("컨텐츠 댓글 PrePersist")
    @Test
    void prePersist() {
        // given
        MemberEntity member = createMemberBasicUserEntity();
        PrimaryCategoryEntity primaryCategory = createPrimaryCategoryEntity();
        SecondaryCategoryEntity secondaryCategory = createSecondaryCategoryEntityBuilder().primaryCategory(primaryCategory).build();
        entityManager.persist(primaryCategory);
        entityManager.persist(secondaryCategory);
        PostEntity postEntity = createPublishedPostEntityBuilder()
                .primaryCategory(primaryCategory)
                .secondaryCategory(secondaryCategory)
                .authMember(member)
                .likeCount(1)
                .viewCount(1L)
                .isPublished(true)
                .build();

        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(postEntity)
                .authMember(member)
                .likeCount(null)
                .isDeletedSoftly(null)
                .isDeletedByAbuseReport(null)
                .isChosen(null)
                .build();

        // when
        entityManager.persist(postEntity);
        entityManager.persist(commentEntity);
        entityManager.flush();

        // then
        assertThat(commentEntity.getLikeCount()).isEqualTo(0);
        assertThat(commentEntity.getIsDeletedSoftly()).isEqualTo(false);
        assertThat(commentEntity.getIsDeletedByAbuseReport()).isEqualTo(false);
        assertThat(commentEntity.getIsChosen()).isEqualTo(false);
    }

    @Test
    @DisplayName("저장한 댓글의 수정 시 버전을 증가시키는 활동 수행")
    void testFlush_givenUpdatedComment_willProcessVersionIncrease() {
        // given
        MemberEntity member = createMemberBasicUserEntity();
        PrimaryCategoryEntity primaryCategory = createPrimaryCategoryEntity();
        SecondaryCategoryEntity secondaryCategory = createSecondaryCategoryEntityBuilder().primaryCategory(primaryCategory).build();
        entityManager.persist(primaryCategory);
        entityManager.persist(secondaryCategory);
        PostEntity postEntity = createPublishedPostEntityBuilder()
                .primaryCategory(primaryCategory)
                .secondaryCategory(secondaryCategory)
                .authMember(member)
                .likeCount(1)
                .viewCount(1L)
                .build();
        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(postEntity)
                .authMember(member)
                .build();
        entityManager.persist(postEntity);
        entityManager.persist(commentEntity);
        entityManager.flush();
        Long versionAfterPersist = commentEntity.getVer();

        // when
        commentEntity.markAsChosen();
        entityManager.flush();

        // then
        assertEquals(0L, versionAfterPersist);
        assertEquals(1L, commentEntity.getVer());
    }

    @ParameterizedTest
    @CsvSource({"true, false, true", "false, true, true", "true, true, true", "false, false, false"})
    @DisplayName("isDeleted로 댓글의 삭제 여부 반환")
    void testIsDeleted_givenDeletionFlags_willReturnWhetherDeleted(boolean isDeletedSoftly, boolean isDeletedByAbuseReport, boolean expected) {
        // given
        CommentEntity comment = createCommentEntityBuilder()
                .isDeletedSoftly(isDeletedSoftly)
                .isDeletedByAbuseReport(isDeletedByAbuseReport)
                .build();

        // when & then
        assertThat(comment.isDeleted()).isEqualTo(expected);
    }

    @Test
    @DisplayName("markAsDeletedSoftly로 isDeletedSoftly만 true로 전환")
    void testMarkAsDeletedSoftly_givenNothing_willConvertIsDeletedSoftlyToTrue() {
        // given & when
        commentEntity.markAsDeletedSoftly();

        // then
        assertEquals(true, commentEntity.getIsDeletedSoftly());
        assertNotEquals(true, commentEntity.getIsDeletedByAbuseReport());
    }

    @Test
    @DisplayName("markAsDeletedByAbuseReport로 isDeletedByAbuseReport만 true로 전환")
    void testMarkAsDeletedByAbuseReport_givenNothing_willConvertIsDeletedByAbuseReportToTrue() {
        // given & when
        commentEntity.markAsDeletedByAbuseReport();

        // then
        assertEquals(true, commentEntity.getIsDeletedByAbuseReport());
        assertNotEquals(true, commentEntity.getIsDeletedSoftly());
    }

    @Test
    @DisplayName("소프트 삭제된 댓글에 대한 markAsNotDeletedByAbuseReport로 isDeletedByAbuseReport만 false로 전환")
    void testMarkAsNotDeletedByAbuseReport_givenDeletedSoftlyComment_willConvertIsDeletedByAbuseReportToFalse() {
        // given
        commentEntity.markAsDeletedSoftly();
        commentEntity.markAsDeletedByAbuseReport();

        // when
        commentEntity.markAsNotDeletedByAbuseReport();

        // then
        assertEquals(false, commentEntity.getIsDeletedByAbuseReport());
        assertEquals(true, commentEntity.getIsDeletedSoftly());
    }

    @Test
    @DisplayName("markAsChosen으로 isChosen을 true로 전환")
    void testMarkAsChosen_givenNothing_willConvertIsChosenToTrue() {
        // given & when
        commentEntity.markAsChosen();

        // then
        assertEquals(true, commentEntity.getIsChosen());
    }

    @Test
    @DisplayName("markAsNotChosen으로 isChosen을 false로 전환")
    void testMarkAsNotChosen_givenChosenComment_willConvertIsChosenToFalse() {
        // given
        commentEntity.markAsChosen();

        // when
        commentEntity.markAsNotChosen();

        // then
        assertEquals(false, commentEntity.getIsChosen());
    }

    @Test
    @DisplayName("같은 객체에 대한 equals 호출")
    void testEquals_givenSameObject_willReturnTrue() {
        //noinspection EqualsWithItself
        assertEquals(commentEntity, commentEntity);
    }

    @Test
    @DisplayName("다른 클래스의 인스턴스에 대한 equals 호출")
    void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
        //noinspection AssertBetweenInconvertibleTypes
        assertNotEquals(testMemberId, commentEntity);
    }

    @Test
    @DisplayName("같은 타입의 인스턴스에 대한 equals 호출")
    void testEquals_givenObjectOfEqualType_willReturnFalse() {
        assertEquals(commentEntity, CommentEntity.builder().comment(commentEntity).build());
    }

    @Test
    @DisplayName("같은 객체에 대한 hashcode 동일성 보장")
    void testHashCode_givenSameObject_willReturnSameHashCode() {
        assertEquals(commentEntity.hashCode(), commentEntity.hashCode());
    }
}
