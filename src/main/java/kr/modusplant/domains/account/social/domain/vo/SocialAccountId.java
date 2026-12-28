package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.social.domain.vo.nullobject.EmptySocialAccountId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import java.util.UUID;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED, force = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SocialAccountId {
    private final UUID value;

    public static SocialAccountId create(UUID uuid) {
        if (uuid == null) {
            return EmptySocialAccountId.create();
        }
        return new SocialAccountId(uuid);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof SocialAccountId socialAccountId)) return false;

        return new EqualsBuilder().append(getValue(), socialAccountId.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
