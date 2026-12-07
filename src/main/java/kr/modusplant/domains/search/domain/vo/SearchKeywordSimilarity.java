package kr.modusplant.domains.search.domain.vo;

import kr.modusplant.domains.search.domain.vo.nullobject.EmptySearchKeywordSimilarity;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import static kr.modusplant.domains.search.domain.exception.enums.SearchErrorCode.SEARCH_KEYWORD_SIMILARITY_OUT_OF_RANGE;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED, force = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SearchKeywordSimilarity {
    private final double value;

    public static SearchKeywordSimilarity create(Double value) {
        if (value == null) {
            return EmptySearchKeywordSimilarity.create();
        }
        if (value < 0 || value > 1) {
            throw new InvalidValueException(SEARCH_KEYWORD_SIMILARITY_OUT_OF_RANGE, "searchKeywordSimilarity");
        }
        return new SearchKeywordSimilarity(value);
    }

    public boolean isEmpty() {
        return false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof SearchKeywordSimilarity searchKeywordSimilarity)) return false;

        return new EqualsBuilder().append(getValue(), searchKeywordSimilarity.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
