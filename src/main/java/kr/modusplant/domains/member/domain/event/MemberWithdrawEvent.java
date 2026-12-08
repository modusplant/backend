package kr.modusplant.domains.member.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class MemberWithdrawEvent {
    private final UUID memberId;
    private final String[] publishedPostUlids;
    private final Map<String, String> chosenCommentPathsByPostUlid;

    public static MemberWithdrawEvent create(UUID memberId, String[] publishedPostUlidArray,
                                             Map<String, String> chosenPostUlidCommentPathMap) {
        if (memberId == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "memberId");
        }
        if (publishedPostUlidArray == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "publishedPostUlidArray");
        }
        if (chosenPostUlidCommentPathMap == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "chosenPostUlidCommentPathMap");
        }
        return new MemberWithdrawEvent(memberId, publishedPostUlidArray, chosenPostUlidCommentPathMap);
    }
}
