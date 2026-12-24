package kr.modusplant.domains.notification.domain.entity;

import kr.modusplant.domains.notification.domain.exception.enums.NotificationErrorCode;
import kr.modusplant.domains.notification.domain.vo.ActorId;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.kernel.Nickname;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public class Actor {
    private final ActorId id;
    private final Nickname nickname;

    public static Actor create(ActorId id, Nickname nickname) {
        if (id == null) {
            throw new EmptyValueException(NotificationErrorCode.EMPTY_ACTOR_ID, "actorId");
        } else if (nickname == null) {
            throw new EmptyValueException(NotificationErrorCode.EMPTY_ACTOR_NICKNAME, "nickname");
        }
        return new Actor(id, nickname);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof Actor actor)) return false;

        return new EqualsBuilder().append(getId(), actor.getId()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getId()).toHashCode();
    }
}
