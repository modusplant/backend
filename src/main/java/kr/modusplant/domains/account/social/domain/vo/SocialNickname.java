package kr.modusplant.domains.account.social.domain.vo;

import kr.modusplant.domains.account.social.domain.vo.nullobject.EmptySocialNickname;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED, force = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SocialNickname {
    private final String value;

    public static SocialNickname create(String value) {
        if (StringUtils.isBlank(value)) {
            return EmptySocialNickname.create();
        }
        return new SocialNickname(value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof SocialNickname socialNickname)) return false;

        return new EqualsBuilder().append(getValue(), socialNickname.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
