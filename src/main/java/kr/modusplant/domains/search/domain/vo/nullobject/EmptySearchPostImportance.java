package kr.modusplant.domains.search.domain.vo.nullobject;

import kr.modusplant.domains.search.domain.vo.SearchPostImportance;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmptySearchPostImportance extends SearchPostImportance {
    public static EmptySearchPostImportance create() {
        return instance;
    }
    private static final EmptySearchPostImportance instance = new EmptySearchPostImportance();

    @Override
    public int getValue() {
        return 0;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }
}
