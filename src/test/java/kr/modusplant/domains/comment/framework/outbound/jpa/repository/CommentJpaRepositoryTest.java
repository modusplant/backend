package kr.modusplant.domains.comment.framework.outbound.jpa.repository;

import kr.modusplant.domains.comment.common.util.framework.outbound.jpa.entity.CommentEntityTestUtils;
import kr.modusplant.domains.comment.framework.outbound.jpa.entity.CommentEntity;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberEntityTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PrimaryCategoryEntityTestUtils;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.SecondaryCategoryEntityTestUtils;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PrimaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.SecondaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PrimaryCategoryJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.SecondaryCategoryJpaRepository;
import kr.modusplant.infrastructure.context.RepositoryOnlyContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RepositoryOnlyContext
public class CommentJpaRepositoryTest implements
        CommentEntityTestUtils, PrimaryCategoryEntityTestUtils, SecondaryCategoryEntityTestUtils, PostEntityTestUtils, MemberEntityTestUtils {

    private final CommentJpaRepository commentRepository;
    private final PrimaryCategoryJpaRepository primaryCategoryRepository;
    private final SecondaryCategoryJpaRepository secondaryCategoryRepository;
    private final PostJpaRepository postRepository;
    private final MemberJpaRepository memberRepository;
    private final TestEntityManager entityManager;

    @Autowired
    public CommentJpaRepositoryTest(CommentJpaRepository commentRepository, PrimaryCategoryJpaRepository primaryCategoryRepository, SecondaryCategoryJpaRepository secondaryCategoryRepository,
                                    PostJpaRepository postRepository, MemberJpaRepository memberRepository,
                                    TestEntityManager entityManager) {
        this.commentRepository = commentRepository;
        this.primaryCategoryRepository = primaryCategoryRepository;
        this.secondaryCategoryRepository = secondaryCategoryRepository;
        this.postRepository = postRepository;
        this.memberRepository = memberRepository;
        this.entityManager = entityManager;
    }

    private PostEntity savedPostEntity;
    private MemberEntity savedMemberEntity;

    @BeforeEach
    void setUp() {
        MemberEntity member = createMemberBasicUserEntity();
        PrimaryCategoryEntity primaryCategory = primaryCategoryRepository.save(createPrimaryCategoryEntity());
        SecondaryCategoryEntity secondaryCategory = secondaryCategoryRepository.save(createSecondaryCategoryEntityBuilder().primaryCategory(primaryCategory).build());
        PostEntity postEntity = createPublishedPostEntityBuilder()
                .primaryCategory(primaryCategory)
                .secondaryCategory(secondaryCategory)
                .authMember(member)
                .likeCount(1)
                .viewCount(1L)
                .isPublished(true)
                .build();

        savedMemberEntity = memberRepository.save(member);
        savedPostEntity = postRepository.save(postEntity);
    }

    @Test
    @DisplayName("게시글 ulid와 구체화된 경로로 컨텐츠 댓글 찾기")
    void findByPostAndPathTest() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(true)
                .build();

        // when
        CommentEntity savedCommentEntity = commentRepository.save(commentEntity);
        CommentEntity result = commentRepository.findByPostUlidAndPath(
                savedCommentEntity.getPost().getUlid(), savedCommentEntity.getPath()).orElseThrow();

        // then
        assertThat(savedCommentEntity).isEqualTo(result);
    }

    @Test
    @DisplayName("게시글 ulid로 컨텐츠 댓글 찾기")
    void findByPostTest() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(true)
                .build();

        // when
        CommentEntity savedCommentEntity = commentRepository.save(commentEntity);
        List<CommentEntity> result = commentRepository.findByPost(savedPostEntity);

        // then
        assertThat(List.of(savedCommentEntity)).isEqualTo(result);
    }

    @Test
    @DisplayName("인증된 회원으로 컨텐츠 댓글 찾기")
    void findByAuthMemberTest() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(true)
                .build();

        // when
        CommentEntity savedCommentEntity = commentRepository.save(commentEntity);
        List<CommentEntity> result = commentRepository.findByAuthMember(savedMemberEntity);

        // then
        assertThat(List.of(savedCommentEntity)).isEqualTo(result);
    }

    @Test
    @DisplayName("댓글을 생성한 회원으로 컨텐츠 댓글 찾기")
    void findByCreateMemberTest() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(true)
                .build();

        // when
        CommentEntity savedCommentEntity = commentRepository.save(commentEntity);
        List<CommentEntity> result = commentRepository.findByAuthMember(savedMemberEntity);

        // then
        assertThat(List.of(savedCommentEntity)).isEqualTo(result);
    }

    @Test
    @DisplayName("댓글 내용으로 컨텐츠 댓글 찾기")
    void findByContentTest() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(true)
                .build();

        // when
        CommentEntity savedCommentEntity = commentRepository.save(commentEntity);
        List<CommentEntity> result = commentRepository.findByContent(savedCommentEntity.getContent());

        // then
        assertThat(result.contains(savedCommentEntity)).isTrue();
    }

    @Test
    @DisplayName("채택된 댓글이 있는 게시글에서 채택된 댓글 반환")
    void testFindFirstByPostUlidAndIsChosenTrue_givenChosenComment_willReturnOptional() {
        // given
        CommentEntity chosenComment = createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(false)
                .isChosen(true)
                .build();
        CommentEntity savedCommentEntity = commentRepository.save(chosenComment);

        // when
        Optional<CommentEntity> result = commentRepository.findFirstByPostUlidAndIsChosenTrue(savedPostEntity.getUlid());

        // then
        assertThat(result.isPresent()).isTrue();
        assertThat(result.orElseThrow()).isEqualTo(savedCommentEntity);
    }

    @Test
    @DisplayName("채택된 댓글이 없는 게시글에서 빈 Optional 반환")
    void testFindFirstByPostUlidAndIsChosenTrue_givenNoChosenComment_willReturnOptional() {
        // given
        commentRepository.save(createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(false)
                .isChosen(false)
                .build());

        // when
        Optional<CommentEntity> result = commentRepository.findFirstByPostUlidAndIsChosenTrue(savedPostEntity.getUlid());

        // then
        assertThat(result.isPresent()).isFalse();
    }

    @Test
    @DisplayName("댓글을 작성한 회원의 식별자로 true 반환")
    void testExistsByPostUlidAndPathAndAuthMemberUuid_givenWriterUuid_willReturnTrue() {
        // given
        saveComment(savedPostEntity);

        // when & then
        assertThat(commentRepository.existsByPostUlidAndPathAndAuthMemberUuid(
                savedPostEntity.getUlid(), "1", savedMemberEntity.getUuid())).isTrue();
    }

    @Test
    @DisplayName("댓글을 작성하지 않은 회원의 식별자로 false 반환")
    void testExistsByPostUlidAndPathAndAuthMemberUuid_givenNonWriterUuid_willReturnFalse() {
        // given
        saveComment(savedPostEntity);

        // when & then
        assertThat(commentRepository.existsByPostUlidAndPathAndAuthMemberUuid(
                savedPostEntity.getUlid(), "1", UUID.randomUUID())).isFalse();
    }

    @Test
    @DisplayName("댓글 엔터티의 소프트 삭제 시 updatedAt 갱신")
    void testMarkAsDeletedSoftly_givenSavedComment_willUpdateUpdatedAt() {
        // given
        saveComment(savedPostEntity);
        entityManager.flush();
        entityManager.clear();
        CommentEntity comment = findComment(savedPostEntity);
        LocalDateTime updatedAtBeforeDeletion = comment.getUpdatedAt();

        // when
        comment.markAsDeletedSoftly();
        commentRepository.saveAll(List.of(comment));
        entityManager.flush();
        entityManager.clear();

        // then
        CommentEntity result = findComment(savedPostEntity);
        assertThat(result.getIsDeletedSoftly()).isTrue();
        assertThat(result.getUpdatedAt()).isAfter(updatedAtBeforeDeletion);
    }

    @Test
    @DisplayName("조회한 뒤 버전이 변경된 댓글의 저장 시 예외 반환")
    void testSaveAndFlush_givenCommentWithStaleVersion_willThrowException() {
        // given
        saveComment(savedPostEntity);
        entityManager.flush();
        entityManager.clear();
        CommentEntity comment = findComment(savedPostEntity);
        entityManager.getEntityManager()
                .createNativeQuery("UPDATE comm_comment SET ver = ver + 1 WHERE post_ulid = :postUlid AND path = :path")
                .setParameter("postUlid", savedPostEntity.getUlid())
                .setParameter("path", comment.getPath())
                .executeUpdate();

        // when
        comment.increaseLikeCount();

        // then
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> commentRepository.saveAndFlush(comment));
    }

    private void saveComment(PostEntity post) {
        commentRepository.save(createCommentEntityBuilder()
                .post(post)
                .authMember(savedMemberEntity)
                .path("1")
                .replyToPath(null)
                .isDeletedSoftly(false)
                .isDeletedByAbuseReport(false)
                .build());
    }

    private CommentEntity findComment(PostEntity post) {
        return commentRepository.findByPostUlidAndPath(post.getUlid(), "1").orElseThrow();
    }

    @Test
    @DisplayName("댓글 엔터티 toString 호출 시 순환 오류 발생 여부 확인")
    void testToString_givenCommCommentEntity_willReturnRepresentative() {
        // given
        CommentEntity commentEntity = createCommentEntityBuilder()
                .post(savedPostEntity)
                .authMember(savedMemberEntity)
                .isDeletedSoftly(true)
                .build();

        // when
        CommentEntity savedCommentEntity = commentRepository.save(commentEntity);

        // then
        assertDoesNotThrow(savedCommentEntity::toString);
    }
}