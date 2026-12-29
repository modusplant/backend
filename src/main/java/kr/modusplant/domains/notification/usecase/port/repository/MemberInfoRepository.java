package kr.modusplant.domains.notification.usecase.port.repository;

import kr.modusplant.domains.notification.domain.vo.ActorId;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.shared.kernel.Nickname;

public interface MemberInfoRepository {
    Nickname getNicknameByActorId(ActorId actorId);

    boolean isWithdrawn(ActorId actorId);

    boolean isWithdrawn(RecipientId recipientId);
}
