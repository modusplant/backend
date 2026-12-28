package kr.modusplant.domains.account.social.usecase.record;

import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

import static kr.modusplant.shared.util.MaskUtils.maskAnyString;
import static kr.modusplant.shared.util.MaskUtils.maskEmail;

public record TempTokenInfo(
        // 가입 대기 중인 임시 토큰에는 연동할 계정이 없으므로 null
        @Nullable UUID accountUuid,
        String email,
        String providerId,
        SocialProvider socialProvider
) {
    @Override
    public @NonNull String toString() {
        return "TempTokenInfo[accountUuid=" + accountUuid +
                ", email=" + maskEmail(email) +
                ", providerId=" + maskAnyString(providerId) +
                ", socialProvider=" + socialProvider +
                "]";
    }
}
