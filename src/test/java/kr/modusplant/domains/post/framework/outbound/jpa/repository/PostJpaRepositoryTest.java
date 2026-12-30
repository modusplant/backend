package kr.modusplant.domains.post.framework.outbound.jpa.repository;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PrimaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.SecondaryCategoryEntity;
import kr.modusplant.infrastructure.context.RepositoryOnlyContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@RepositoryOnlyContext
class PostJpaRepositoryTest implements PostEntityTestUtils {

    private final PostJpaRepository postRepository;
    private final PrimaryCategoryJpaRepository primaryCategoryRepository;
    private final SecondaryCategoryJpaRepository secondaryCategoryRepository;
    private final MemberJpaRepository memberRepository;

    @Autowired
    PostJpaRepositoryTest(PostJpaRepository postRepository, PrimaryCategoryJpaRepository primaryCategoryRepository,
                          SecondaryCategoryJpaRepository secondaryCategoryRepository, MemberJpaRepository memberRepository) {
        this.postRepository = postRepository;
        this.primaryCategoryRepository = primaryCategoryRepository;
        this.secondaryCategoryRepository = secondaryCategoryRepository;
        this.memberRepository = memberRepository;
    }

    @Test
    @DisplayName("삭제되지 않은 게시글이면 true 반환")
    void testExistsByUlidAndIsDeletedSoftlyFalse_givenNotDeletedPost_willReturnTrue() {
        // given
        PostEntity postEntity = savePostEntity();

        // when & then
        assertThat(postRepository.existsByUlidAndIsDeletedSoftlyFalse(postEntity.getUlid())).isTrue();
    }

    @Test
    @DisplayName("삭제된 게시글이면 false 반환")
    void testExistsByUlidAndIsDeletedSoftlyFalse_givenSoftlyDeletedPost_willReturnFalse() {
        // given
        PostEntity postEntity = savePostEntity();
        postEntity.markAsDeletedSoftly();
        postRepository.save(postEntity);

        // when & then
        assertThat(postRepository.existsByUlidAndIsDeletedSoftlyFalse(postEntity.getUlid())).isFalse();
    }

    private PostEntity savePostEntity() {
        MemberEntity member = memberRepository.save(createMemberBasicUserEntity());
        PrimaryCategoryEntity primaryCategory = primaryCategoryRepository.save(createPrimaryCategoryEntity());
        SecondaryCategoryEntity secondaryCategory = secondaryCategoryRepository.save(
                createSecondaryCategoryEntityBuilder().primaryCategory(primaryCategory).build());
        return postRepository.save(createPublishedPostEntityBuilder()
                .primaryCategory(primaryCategory)
                .secondaryCategory(secondaryCategory)
                .authMember(member)
                .build());
    }
}
