package kr.modusplant.domains.notification.domain.entity;

import kr.modusplant.domains.notification.common.util.domain.entity.ActorTestUtils;
import kr.modusplant.domains.notification.domain.exception.enums.NotificationErrorCode;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.kernel.Nickname;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ActorTest implements ActorTestUtils {

    @Nested
    @DisplayName("Actor 생성 테스트")
    class CreationTests {

        @Test
        @DisplayName("유효한 ID와 닉네임으로 Actor 반환")
        void testCreate_givenValidIdAndNickname_willReturnActor() {
            // given
            Nickname nickname = Nickname.create("테스터1");

            // when
            Actor actor = Actor.create(testActorId, nickname);

            // then
            assertEquals(testActorId, actor.getId());
            assertEquals(nickname, actor.getNickname());
        }

        @Test
        @DisplayName("null ID일 때 예외 반환")
        void testCreate_givenNullId_willThrowException() {
            // when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                    Actor.create(null, testActor.getNickname()));

            // then
            assertEquals(NotificationErrorCode.EMPTY_ACTOR_ID, exception.getErrorCode());
        }

        @Test
        @DisplayName("null 닉네임일 때 예외 반환")
        void testCreate_givenNullNickname_willThrowException() {
            // when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                    Actor.create(testActorId, null));

            // then
            assertEquals(NotificationErrorCode.EMPTY_ACTOR_NICKNAME, exception.getErrorCode());
        }

    }

    @Nested
    @DisplayName("Equals와 HashCode 테스트")
    class EqualsAndHashCodeTests {

        @Test
        @DisplayName("같은 ID와 다른 닉네임으로 참 반환")
        void testEquals_givenSameIdAndDifferentNickname_willReturnTrue() {
            // given
            Actor actor = Actor.create(testActorId, Nickname.create("테스터1"));

            // when & then
            assertEquals(testActor, actor);
            assertEquals(testActor.hashCode(), actor.hashCode());
        }

        @Test
        @DisplayName("다른 클래스 인스턴스로 거짓 반환")
        void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
            //noinspection AssertBetweenInconvertibleTypes
            assertNotEquals(testActor, testActorId);
        }

        @Test
        @DisplayName("다른 ID로 거짓 반환")
        void testEquals_givenDifferentId_willReturnFalse() {
            assertNotEquals(testActor, Actor.create(testActorId2, testActor.getNickname()));
        }

    }
}
