package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.shared.enums.Role;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.kernel.enums.KernelErrorCode;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class NewSocialAccountProfile {
    private final SocialCredentials socialCredentials;
    private final Email email;
    private final Nickname nickname;
    private final Role role;

    public static NewSocialAccountProfile create(SocialCredentials socialCredentials, Email email, Nickname nickname, Role role) {
        if (socialCredentials == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "socialCredentials");
        }
        if (email == null) {
            throw new EmptyValueException(KernelErrorCode.EMPTY_EMAIL, "email");
        }
        if (nickname == null) {
            throw new EmptyValueException(KernelErrorCode.EMPTY_NICKNAME, "nickname");
        }
        if (role == null) {
            throw new EmptyValueException(GeneralErrorCode.EMPTY_VALUE, "role");
        }
        return new NewSocialAccountProfile(socialCredentials, email, nickname, role);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof NewSocialAccountProfile newSocialAccountProfile)) return false;

        return new EqualsBuilder()
                .append(getSocialCredentials(), newSocialAccountProfile.getSocialCredentials())
                .append(getEmail(), newSocialAccountProfile.getEmail())
                .append(getNickname(), newSocialAccountProfile.getNickname())
                .append(getRole(), newSocialAccountProfile.getRole())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17,37)
                .append(getSocialCredentials())
                .append(getEmail())
                .append(getNickname())
                .append(getRole())
                .toHashCode();
    }
}
