package kr.modusplant.infrastructure.prohibitedword.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PostAutoAbuseReportDeleteEvent {
    private final String postUlid;

    public static PostAutoAbuseReportDeleteEvent create(String postUlid) {
        if (StringUtils.isBlank(postUlid)) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "postUlid");
        }
        return new PostAutoAbuseReportDeleteEvent(postUlid);
    }
}
