package kr.modusplant.domains.search.domain.vo.nullobject;

import kr.modusplant.domains.search.domain.vo.SearchKeywordSimilarity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmptySearchKeywordSimilarity extends SearchKeywordSimilarity {
    public static EmptySearchKeywordSimilarity create() {
        return instance;
    }
    private static final EmptySearchKeywordSimilarity instance = new EmptySearchKeywordSimilarity();

    @Override
    public double getValue() {
        return -1;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }
}
