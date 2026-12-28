package kr.modusplant.domains.account.social.domain.vo.nullobject;

import kr.modusplant.domains.account.social.domain.vo.SocialAccountId;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmptySocialAccountId extends SocialAccountId {
    private static final EmptySocialAccountId instance = new EmptySocialAccountId();

    public static EmptySocialAccountId create() {
        return instance;
    }

    @Override
    public UUID getValue() {
        return null;
    }
}
