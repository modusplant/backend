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
    private final Map<String, String> chosenCommentPathsByPostUlid;

    public static MemberWithdrawEvent create(UUID memberId, Map<String, String> chosenPostUlidCommentPathMap) {
        if (memberId == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "memberId");
        }
        if (chosenPostUlidCommentPathMap == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "chosenPostUlidCommentPathMap");
        }
        return new MemberWithdrawEvent(memberId, chosenPostUlidCommentPathMap);
    }
}
