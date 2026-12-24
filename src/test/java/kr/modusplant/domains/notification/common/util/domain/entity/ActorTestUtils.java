package kr.modusplant.domains.notification.common.util.domain.entity;

import kr.modusplant.domains.notification.common.util.domain.vo.ActorIdTestUtils;
import kr.modusplant.domains.notification.domain.entity.Actor;
import kr.modusplant.shared.kernel.Nickname;

import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_ACTOR_NICKNAME;

public interface ActorTestUtils extends ActorIdTestUtils {
    Actor testActor = Actor.create(ActorIdTestUtils.testActorId, Nickname.create(TEST_NOTIFICATION_ACTOR_NICKNAME));
    Actor testActor2 = Actor.create(ActorIdTestUtils.testActorId2, Nickname.create("ACTOR2"));
}
