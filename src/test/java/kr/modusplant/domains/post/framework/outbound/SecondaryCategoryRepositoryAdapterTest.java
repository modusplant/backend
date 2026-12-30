package kr.modusplant.domains.post.framework.outbound;

import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.domains.post.domain.vo.PrimaryCategoryId;
import kr.modusplant.domains.post.domain.vo.SecondaryCategory;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PrimaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.SecondaryCategoryEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.mapper.supers.SecondaryCategoryJpaMapper;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PrimaryCategoryJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.SecondaryCategoryJpaRepository;
import kr.modusplant.shared.exception.InvalidValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class SecondaryCategoryRepositoryAdapterTest {
    private final PrimaryCategoryJpaRepository primaryCategoryJpaRepository = Mockito.mock(PrimaryCategoryJpaRepository.class);
    private final SecondaryCategoryJpaRepository secondaryCategoryJpaRepository = Mockito.mock(SecondaryCategoryJpaRepository.class);
    private final SecondaryCategoryJpaMapper secondaryCategoryJpaMapper = Mockito.mock(SecondaryCategoryJpaMapper.class);
    private final SecondaryCategoryRepositoryAdapter secondaryCategoryRepositoryAdapter = new SecondaryCategoryRepositoryAdapter(
            primaryCategoryJpaRepository, secondaryCategoryJpaRepository, secondaryCategoryJpaMapper);
    private final PrimaryCategoryId primaryCategoryId = Mockito.mock(PrimaryCategoryId.class);

    @Test
    @DisplayName("1차 항목에 속한 2차 항목 목록 반환")
    void testGetSecondaryCategoriesByPrimaryCategory_givenExistingPrimaryCategoryId_willReturnList() {
        // given
        PrimaryCategoryEntity primaryCategoryEntity = Mockito.mock(PrimaryCategoryEntity.class);
        SecondaryCategoryEntity secondaryCategoryEntity = Mockito.mock(SecondaryCategoryEntity.class);
        SecondaryCategory secondaryCategory = Mockito.mock(SecondaryCategory.class);
        given(primaryCategoryId.getValue()).willReturn(1);
        given(primaryCategoryJpaRepository.findById(1)).willReturn(Optional.of(primaryCategoryEntity));
        given(secondaryCategoryJpaRepository.findByPrimaryCategoryOrderByOrderAsc(primaryCategoryEntity))
                .willReturn(List.of(secondaryCategoryEntity));
        given(secondaryCategoryJpaMapper.toSecondaryCategory(secondaryCategoryEntity)).willReturn(secondaryCategory);

        // when
        List<SecondaryCategory> result =
                secondaryCategoryRepositoryAdapter.getSecondaryCategoriesByPrimaryCategory(primaryCategoryId);

        // then
        assertThat(result).containsExactly(secondaryCategory);
    }

    @Test
    @DisplayName("1차 항목이 없으면 예외 반환")
    void testGetSecondaryCategoriesByPrimaryCategory_givenAbsentPrimaryCategoryId_willThrowException() {
        // given
        given(primaryCategoryId.getValue()).willReturn(1);
        given(primaryCategoryJpaRepository.findById(1)).willReturn(Optional.empty());

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class, () ->
                secondaryCategoryRepositoryAdapter.getSecondaryCategoriesByPrimaryCategory(primaryCategoryId));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.INVALID_CATEGORY_ID);
    }
}
