package kr.modusplant.domains.account.social.domain.vo.enums;

import kr.modusplant.shared.enums.AuthProvider;
import lombok.Getter;

@Getter
public enum SocialProvider {
    GOOGLE("google"),
    KAKAO("kakao");

    private final String value;

    SocialProvider(String value) {
        this.value = value;
    }

    public static AuthProvider toAuthProvider(SocialProvider socialProvider) {
        return switch (socialProvider) {
            case KAKAO -> AuthProvider.KAKAO;
            case GOOGLE -> AuthProvider.GOOGLE;
            case null -> null;
        };
    }
}
