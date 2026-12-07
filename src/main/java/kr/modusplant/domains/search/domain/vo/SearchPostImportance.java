package kr.modusplant.domains.search.domain.vo;

import kr.modusplant.domains.search.domain.vo.nullobject.EmptySearchPostImportance;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import static kr.modusplant.domains.search.domain.exception.enums.SearchErrorCode.SEARCH_POST_IMPORTANCE_OUT_OF_RANGE;

@NoArgsConstructor(access = AccessLevel.PROTECTED, force = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SearchPostImportance {
    private final Importance importance;
    private static final SearchPostImportance searchPostImportanceTitle = new SearchPostImportance(Importance.TITLE);
    private static final SearchPostImportance searchPostImportanceContent = new SearchPostImportance(Importance.CONTENT);
    private static final SearchPostImportance searchPostImportanceCommentContent = new SearchPostImportance(Importance.COMMENT_CONTENT);
    private static final SearchPostImportance searchPostImportanceOthers = new SearchPostImportance(Importance.OTHERS);

    public static SearchPostImportance create(Integer value) {
        if (value == null) {
            return EmptySearchPostImportance.create();
        }
        if (value < 1 || value > 4) {
            throw new InvalidValueException(SEARCH_POST_IMPORTANCE_OUT_OF_RANGE, "searchPostImportance");
        }
        if (value.equals(4)) {
            return searchPostImportanceTitle;
        } else if (value.equals(3)) {
            return searchPostImportanceContent;
        } else if (value.equals(2)) {
            return searchPostImportanceCommentContent;
        } else {
            return searchPostImportanceOthers;
        }
    }

    public static SearchPostImportance title() {
        return searchPostImportanceTitle;
    }

    public static SearchPostImportance content() {
        return searchPostImportanceContent;
    }

    public static SearchPostImportance commentContent() {
        return searchPostImportanceCommentContent;
    }

    public static SearchPostImportance others() {
        return searchPostImportanceOthers;
    }

    public int getValue() {
        return importance.getValue();
    }

    public boolean isEmpty() {
        return false;
    }

    @Getter
    private enum Importance {
        TITLE(4),
        CONTENT(3),
        COMMENT_CONTENT(2),
        OTHERS(1);

        private final int value;

        Importance(int value) {
            this.value = value;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof SearchPostImportance searchPostImportance)) return false;

        return new EqualsBuilder().append(getValue(), searchPostImportance.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
