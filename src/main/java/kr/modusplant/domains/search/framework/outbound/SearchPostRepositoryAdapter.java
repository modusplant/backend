package kr.modusplant.domains.search.framework.outbound;

import kr.modusplant.domains.search.domain.enums.SearchPostTarget;
import kr.modusplant.domains.search.domain.vo.*;
import kr.modusplant.domains.search.framework.outbound.jooq.repository.SearchPostJooqRepository;
import kr.modusplant.domains.search.usecase.model.read.SearchPostReadModel;
import kr.modusplant.domains.search.usecase.port.repository.SearchPostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class SearchPostRepositoryAdapter implements SearchPostRepository {
    private final SearchPostJooqRepository searchPostJooqRepository;

    @Override
    public List<SearchPostReadModel> searchByKeywordWithLatest(
            SearchKeyword keyword, SearchPostTarget target,
            Integer primaryCategoryId, List<Integer> secondaryCategoryIds,
            SearchPostId searchPostId, SearchPostPublishedAt searchPostPublishedAt,
            SearchResultListSize searchResultListSize, SearcherId searcherIdVO) {
        return searchPostJooqRepository.searchByKeywordWithLatest(
                keyword.getValue(), target, primaryCategoryId, secondaryCategoryIds,
                searchPostId.getValue(), searchPostPublishedAt.getValue(),
                searchResultListSize.getValue(), searcherIdVO.getValue());
    }

    @Override
    public List<SearchPostReadModel> searchByKeywordWithRelevance(
            SearchKeyword keyword, SearchPostTarget target,
            Integer primaryCategoryId, List<Integer> secondaryCategoryIds,
            SearchPostId searchPostId, SearchPostPublishedAt searchPostPublishedAt,
            SearchPostImportance searchPostImportance, SearchKeywordSimilarity searchKeywordSimilarity,
            SearchResultListSize searchResultListSize, SearcherId searcherIdVO) {
        return searchPostJooqRepository.searchByKeywordWithRelevance(
                keyword.getValue(), target, primaryCategoryId, secondaryCategoryIds,
                searchPostId.getValue(), searchPostPublishedAt.getValue(),
                searchPostImportance.isEmpty() ? null : searchPostImportance.getValue(),
                searchKeywordSimilarity.isEmpty() ? null : searchKeywordSimilarity.getValue(),
                searchResultListSize.getValue(), searcherIdVO.getValue());
    }
}
