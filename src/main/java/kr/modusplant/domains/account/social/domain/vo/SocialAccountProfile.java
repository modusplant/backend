package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.shared.exception.EmptyAccountIdException;
import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.account.social.domain.vo.nullobject.EmptySocialAccountId;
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
public class SocialAccountProfile {
    private final SocialAccountId accountId;
    private final SocialCredentials socialCredentials;
    private final Email email;
    private final Nickname nickname;
    private final Role role;

    public static SocialAccountProfile create(AccountId accountId, SocialCredentials socialCredentials, Email email, Nickname nickname, Role role) {
        if (accountId == null) {
            throw new EmptyAccountIdException();
        }
        validateCommonFields(socialCredentials, email, nickname, role);
        return new SocialAccountProfile(SocialAccountId.create(accountId.getValue()), socialCredentials, email, nickname, role);
    }

    public static SocialAccountProfile createNewAccount(SocialCredentials socialCredentials, Email email, Nickname nickname, Role role) {
        validateCommonFields(socialCredentials, email, nickname, role);
        return new SocialAccountProfile(EmptySocialAccountId.create(), socialCredentials, email, nickname, role);
    }

    private static void validateCommonFields(SocialCredentials socialCredentials, Email email, Nickname nickname, Role role) {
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
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof SocialAccountProfile socialAccountProfile)) return false;

        return new EqualsBuilder()
                .append(getAccountId(), socialAccountProfile.getAccountId())
                .append(getSocialCredentials(), socialAccountProfile.getSocialCredentials())
                .append(getEmail(), socialAccountProfile.getEmail())
                .append(getNickname(), socialAccountProfile.getNickname())
                .append(getRole(), socialAccountProfile.getRole())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17,37)
                .append(getAccountId())
                .append(getSocialCredentials())
                .append(getEmail())
                .append(getNickname())
                .append(getRole())
                .toHashCode();
    }
}
