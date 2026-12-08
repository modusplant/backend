package kr.modusplant.infrastructure.jwt.task;

import kr.modusplant.shared.exception.EmptyValueException;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.EMPTY_VALUE;
import static kr.modusplant.shared.util.MaskUtils.maskAnyString;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AccessTokenBlacklistTask {
    private final String accessToken;

    public static AccessTokenBlacklistTask create(String accessToken) {
        if (StringUtils.isBlank(accessToken)) {
            throw new EmptyValueException(EMPTY_VALUE, "accessToken");
        }
        return new AccessTokenBlacklistTask(accessToken);
    }

    @Override
    public @NonNull String toString() {
        return "AccessTokenBlacklistTask[accessToken=" + maskAnyString(accessToken) + "]";
    }
}
