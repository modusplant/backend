package kr.modusplant.domains.notification.domain.vo;

import kr.modusplant.domains.notification.common.util.domain.vo.ActorIdTestUtils;
import kr.modusplant.domains.notification.domain.exception.enums.NotificationErrorCode;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_ACTOR_ID;
import static org.junit.jupiter.api.Assertions.*;

class ActorIdTest implements ActorIdTestUtils {

    @Nested
    @DisplayName("ActorId fromUuid 테스트")
    class FromUuidTests {

        @Test
        @DisplayName("유효한 UUID로 ActorId 반환")
        void testFromUuid_givenValidUuid_willReturnActorId() {
            assertEquals(TEST_NOTIFICATION_ACTOR_ID, ActorId.fromUuid(TEST_NOTIFICATION_ACTOR_ID).getValue());
        }

        @Test
        @DisplayName("null UUID일 때 예외 반환")
        void testFromUuid_givenNull_willThrowException() {
            // when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () -> ActorId.fromUuid(null));

            // then
            assertEquals(NotificationErrorCode.EMPTY_ACTOR_ID, exception.getErrorCode());
        }
    }

    @Nested
    @DisplayName("ActorId fromString 테스트")
    class FromStringTests {

        @Test
        @DisplayName("유효한 UUID 문자열로 ActorId 반환")
        void testFromString_givenValidUuidString_willReturnActorId() {
            assertEquals(TEST_NOTIFICATION_ACTOR_ID, ActorId.fromString(TEST_NOTIFICATION_ACTOR_ID.toString()).getValue());
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("null이나 빈 문자열일 때 예외 반환")
        void testFromString_givenNullOrBlank_willThrowException(String value) {
            // when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () -> ActorId.fromString(value));

            // then
            assertEquals(NotificationErrorCode.EMPTY_ACTOR_ID, exception.getErrorCode());
        }

        @Test
        @DisplayName("유효하지 않은 UUID 문자열일 때 예외 반환")
        void testFromString_givenInvalidUuidString_willThrowException() {
            // when
            InvalidValueException exception = assertThrows(InvalidValueException.class, () -> ActorId.fromString("invalid-uuid"));

            // then
            assertEquals(NotificationErrorCode.INVALID_ACTOR_ID, exception.getErrorCode());
        }
    }

    @Nested
    @DisplayName("Equals와 HashCode 테스트")
    class EqualsAndHashCodeTests {

        @Test
        @DisplayName("같은 UUID로 참 반환")
        void testEquals_givenSameUuid_willReturnTrue() {
            // given
            ActorId actorId = ActorId.fromUuid(TEST_NOTIFICATION_ACTOR_ID);

            // when & then
            assertEquals(testActorId, actorId);
            assertEquals(testActorId.hashCode(), actorId.hashCode());
        }

        @Test
        @DisplayName("다른 클래스 인스턴스로 거짓 반환")
        void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
            //noinspection AssertBetweenInconvertibleTypes
            assertNotEquals(testActorId, UUID.randomUUID());
        }

        @Test
        @DisplayName("다른 UUID로 거짓 반환")
        void testEquals_givenDifferentUuid_willReturnFalse() {
            assertNotEquals(testActorId, testActorId2);
        }
    }
}
