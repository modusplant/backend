package kr.modusplant.domains.account.social.domain.entity;

import kr.modusplant.domains.account.social.domain.vo.SocialCredentials;
import kr.modusplant.domains.account.social.domain.vo.SocialNickname;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.shared.kernel.Email;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

@Getter
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public class SocialProfile {
    private final SocialCredentials socialCredentials;
    private final Email email;
    private final SocialNickname socialNickname;

    public static SocialProfile create(SocialProvider socialProvider, String providerId, Email email, SocialNickname socialNickname) {
        return new SocialProfile(
                SocialCredentials.create(SocialProvider.toAuthProvider(socialProvider), providerId),
                email,
                socialNickname);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof SocialProfile socialProfile)) return false;

        return new EqualsBuilder().append(getSocialCredentials(), socialProfile.getSocialCredentials()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getSocialCredentials()).toHashCode();
    }

}
