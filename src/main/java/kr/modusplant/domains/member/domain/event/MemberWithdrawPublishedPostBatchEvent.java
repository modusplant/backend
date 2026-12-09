package kr.modusplant.domains.member.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ArrayUtils;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class MemberWithdrawPublishedPostBatchEvent {
    private final String[] publishedPostUlids;

    public static MemberWithdrawPublishedPostBatchEvent create(String[] publishedPostUlidArray) {
        if (ArrayUtils.isEmpty(publishedPostUlidArray)) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "publishedPostUlidArray");
        }
        return new MemberWithdrawPublishedPostBatchEvent(publishedPostUlidArray);
    }
}
