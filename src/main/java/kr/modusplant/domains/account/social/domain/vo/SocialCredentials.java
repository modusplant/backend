package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.social.domain.exception.EmptyValueException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SocialCredentials {
    private final AuthProvider provider;
    private final String providerId;

    private static final int KAKAO_PROVIDER_ID_MAX_LENGTH = 19;
    private static final int GOOGLE_PROVIDER_ID_MAX_LENGTH = 255;

    public static SocialCredentials create(AuthProvider provider, String providerId) {
        validateSocialProvider(provider,providerId);
        return new SocialCredentials(provider, providerId);
    }

    public static SocialCredentials createKakao(String providerId) {
        validateSocialProvider(AuthProvider.KAKAO,providerId);
        return new SocialCredentials(AuthProvider.KAKAO, providerId);
    }

    public static SocialCredentials createGoogle(String providerId) {
        validateSocialProvider(AuthProvider.GOOGLE,providerId);
        return new SocialCredentials(AuthProvider.GOOGLE, providerId);
    }

    public static SocialCredentials createBasicKakao(String providerId) {
        validateSocialProvider(AuthProvider.BASIC_KAKAO,providerId);
        return new SocialCredentials(AuthProvider.BASIC_KAKAO,providerId);
    }

    public static SocialCredentials createBasicGoogle(String providerId) {
        validateSocialProvider(AuthProvider.BASIC_GOOGLE, providerId);
        return new SocialCredentials(AuthProvider.BASIC_GOOGLE, providerId);
    }

    private static void validateSocialProvider(AuthProvider provider, String providerId) {
        if (provider == null) {
            throw new EmptyValueException(SocialIdentityErrorCode.EMPTY_PROVIDER);
        }
        if(provider == AuthProvider.BASIC) {
            if (providerId != null && !providerId.isBlank())
                throw new InvalidValueException(SocialIdentityErrorCode.INVALID_PROVIDER_ID, "providerId");
            return;
        }
        if (providerId == null || providerId.isBlank()) {
            throw new EmptyValueException(SocialIdentityErrorCode.EMPTY_PROVIDER_ID);
        }
        if ((provider == AuthProvider.KAKAO || provider == AuthProvider.BASIC_KAKAO)
                && providerId.length() > KAKAO_PROVIDER_ID_MAX_LENGTH) {
            throw new InvalidValueException(SocialIdentityErrorCode.INVALID_PROVIDER_ID, "providerId");
        }
        if ((provider == AuthProvider.GOOGLE || provider == AuthProvider.BASIC_GOOGLE)
                && providerId.length() > GOOGLE_PROVIDER_ID_MAX_LENGTH) {
            throw new InvalidValueException(SocialIdentityErrorCode.INVALID_PROVIDER_ID, "providerId");
        }
    }

    public boolean isPureBasic() {
        return this.provider == AuthProvider.BASIC;
    }

    public boolean isGoogle() {
        return this.provider == AuthProvider.GOOGLE || this.provider == AuthProvider.BASIC_GOOGLE;
    }

    public boolean isKakao() {
        return this.provider == AuthProvider.KAKAO || this.provider == AuthProvider.BASIC_KAKAO;
    }

    public boolean isLinked() {
        return this.provider == AuthProvider.BASIC_KAKAO || this.provider == AuthProvider.BASIC_GOOGLE;
    }

    public boolean isPureSocial() {
        return this.provider == AuthProvider.KAKAO || this.provider == AuthProvider.GOOGLE;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof SocialCredentials socialCredentials)) return false;

        return new EqualsBuilder()
                .append(getProvider(), socialCredentials.getProvider())
                .append(getProviderId(), socialCredentials.getProviderId())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getProvider())
                .append(getProviderId()).toHashCode();
    }
}
