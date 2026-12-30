package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.post.domain.vo.PrimaryCategory;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PrimaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.mapper.supers.PrimaryCategoryJpaMapper;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PrimaryCategoryJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class PrimaryCategoryRepositoryAdapterTest {
    private final PrimaryCategoryJpaRepository primaryCategoryJpaRepository = Mockito.mock(PrimaryCategoryJpaRepository.class);
    private final PrimaryCategoryJpaMapper primaryCategoryJpaMapper = Mockito.mock(PrimaryCategoryJpaMapper.class);
    private final PrimaryCategoryRepositoryAdapter primaryCategoryRepositoryAdapter =
            new PrimaryCategoryRepositoryAdapter(primaryCategoryJpaRepository, primaryCategoryJpaMapper);

    @Test
    @DisplayName("순서대로 정렬된 1차 항목 목록 반환")
    void testGetPrimaryCategories_givenSavedCategories_willReturnList() {
        // given
        PrimaryCategoryEntity entity = Mockito.mock(PrimaryCategoryEntity.class);
        PrimaryCategory primaryCategory = Mockito.mock(PrimaryCategory.class);
        given(primaryCategoryJpaRepository.findAllByOrderByOrderAsc()).willReturn(List.of(entity));
        given(primaryCategoryJpaMapper.toPrimaryCategory(entity)).willReturn(primaryCategory);

        // when
        List<PrimaryCategory> result = primaryCategoryRepositoryAdapter.getPrimaryCategories();

        // then
        assertThat(result).containsExactly(primaryCategory);
    }
}
