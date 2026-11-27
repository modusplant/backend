package kr.modusplant.domains.record.domain.vo.nullobject;

import kr.modusplant.domains.record.domain.vo.RecordDescription;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmptyRecordDescription extends RecordDescription {
    public static EmptyRecordDescription create() {
        return instance;
    }
    private static final EmptyRecordDescription instance = new EmptyRecordDescription();

    @Override
    public String getValue() {
        return null;
    }
}
