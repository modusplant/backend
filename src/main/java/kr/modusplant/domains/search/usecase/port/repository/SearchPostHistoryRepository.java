package kr.modusplant.domains.search.usecase.port.repository;

import kr.modusplant.domains.search.domain.vo.SearchKeyword;
import kr.modusplant.domains.search.domain.vo.SearcherId;

import java.util.List;

public interface SearchPostHistoryRepository {
    void saveSearchKeyword(SearchKeyword searchKeyword, SearcherId searcherId);

    List<SearchKeyword> getSearchHistory(SearcherId searcherId, int size);

    void removeSearchKeyword(SearchKeyword searchKeyword, SearcherId searcherId);

    void removeAllSearchHistory(SearcherId searcherId);
}
