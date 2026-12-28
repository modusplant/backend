package kr.modusplant.domains.account.social.domain.vo.nullobject;

import kr.modusplant.domains.account.social.domain.vo.SocialNickname;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmptySocialNickname extends SocialNickname {
    private static final EmptySocialNickname instance = new EmptySocialNickname();

    public static EmptySocialNickname create() {
        return instance;
    }

    @Override
    public String getValue() {
        return null;
    }
}
