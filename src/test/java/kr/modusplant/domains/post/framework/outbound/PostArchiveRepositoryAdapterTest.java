package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostArchiveEntityTestUtils;
import kr.modusplant.domains.post.common.util.framework.outbound.jpa.entity.PostEntityTestUtils;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostArchiveEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.mapper.supers.PostArchiveJpaMapper;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostArchiveJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class PostArchiveRepositoryAdapterTest implements PostEntityTestUtils, PostArchiveEntityTestUtils {
    private final PostArchiveJpaRepository postArchiveJpaRepository = Mockito.mock(PostArchiveJpaRepository.class);
    private final PostArchiveJpaMapper postArchiveJpaMapper = Mockito.mock(PostArchiveJpaMapper.class);
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final PostArchiveRepositoryAdapter postArchiveRepositoryAdapter = new PostArchiveRepositoryAdapter(
            postArchiveJpaRepository, postArchiveJpaMapper, postJpaRepository
    );

    @Test
    @DisplayName("게시글 아카이브로 게시글 저장")
    void testSave_givenPostId_willSavePostArchive() {
        // given
        PostArchiveEntity postArchiveEntity = createPostArchiveEntity();
        PostEntity postEntity = createPublishedPostEntityBuilderWithUuid().build();

        given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));
        given(postArchiveJpaMapper.toPostArchiveEntity(postEntity)).willReturn(postArchiveEntity);
        given(postArchiveJpaRepository.save(postArchiveEntity)).willReturn(postArchiveEntity);

        // when
        postArchiveRepositoryAdapter.save(testPostId);

        // then
        verify(postJpaRepository).findByUlid(postEntity.getUlid());
        verify(postArchiveJpaMapper).toPostArchiveEntity(postEntity);
        verify(postArchiveJpaRepository).save(postArchiveEntity);
    }

}