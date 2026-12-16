package kr.modusplant.infrastructure.prohibitedword.event;

import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.List;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PostProhibitedWordMatchInspectedEvent {
    private final String postUlid;
    private final List<List<ProhibitedWordMatch>> matches;
    private final boolean isMaskCharacterPresent;

    public static PostProhibitedWordMatchInspectedEvent create(
            String postUlid, List<List<ProhibitedWordMatch>> matches, boolean isMaskCharacterPresent) {
        if (StringUtils.isBlank(postUlid)) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "postUlid");
        }
        return new PostProhibitedWordMatchInspectedEvent(postUlid, matches, isMaskCharacterPresent);
    }
}
