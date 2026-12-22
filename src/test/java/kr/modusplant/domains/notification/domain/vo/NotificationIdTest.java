package kr.modusplant.domains.notification.domain.vo;

import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.domain.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.generator.UlidGeneratorHolder;
import kr.modusplant.shared.library.jpa.generator.UlidIdGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.util.StringUtils;

import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_ULID;
import static kr.modusplant.shared.constant.Regex.PATTERN_ULID;
import static org.junit.jupiter.api.Assertions.*;

class NotificationIdTest implements NotificationTestUtils {
    @SuppressWarnings("unused")
    private final UlidGeneratorHolder ulidGeneratorHolder = new UlidGeneratorHolder(new UlidIdGenerator());

    @Nested
    @DisplayName("NotificationId generate 테스트")
    class GenerateTests {

        @Test
        @DisplayName("파라미터 없이 NotificationId 반환")
        void testGenerate_givenNoParameter_willReturnNotificationId() {
            // when
            NotificationId notificationId = NotificationId.generate();

            // then
            assertNotNull(notificationId);
            assertNotNull(notificationId.getValue());
            assertEquals(26, notificationId.getValue().length());
            assertTrue(PATTERN_ULID.matcher(notificationId.getValue()).matches());
        }
    }

    @Nested
    @DisplayName("NotificationId create 테스트")
    class CreateTests {

        @Test
        @DisplayName("유효한 ULID로 NotificationId 반환")
        void testCreate_givenUlid_willReturnNotificationId() {
            assertFalse(StringUtils.isBlank(testNotificationId.getValue()));
            assertFalse(testNotificationId.getValue().length() != 26);
            assertTrue(PATTERN_ULID.matcher(testNotificationId.getValue()).matches());
            assertNotNull(testNotificationId);
            assertEquals(TEST_NOTIFICATION_ULID, testNotificationId.getValue());
        }

        @Test
        @DisplayName("null이나 빈 ULID일 때 예외 반환")
        void testCreate_givenNullOrEmptyNotificationId_willThrowException() {
            assertThrows(EmptyValueException.class, () -> NotificationId.create(null));
            assertThrows(EmptyValueException.class, () -> NotificationId.create(""));
            assertThrows(EmptyValueException.class, () -> NotificationId.create("   "));
        }

        @Test
        @DisplayName("유효하지 않은 ULID일 때 예외 반환")
        void testCreate_givenInvalidUlid_willThrowException() {
            assertThrows(InvalidValueException.class, () -> NotificationId.create("01K59D7R5ZT51X9HVZXGK4A6W")); // 25자
            assertThrows(InvalidValueException.class, () -> NotificationId.create("01K59D7R5ZT51X9HVZXGK4A6W@")); // 유효하지 않은 문자 @포함
        }
    }

    @Nested
    @DisplayName("Equals와 HashCode 테스트")
    class EqualsAndHashCodeTests {

        @Test
        @DisplayName("같은 객체로 참 반환")
        void testEquals_givenSameObject_willReturnTrue() {
            assertEquals(testNotificationId, testNotificationId);
            assertEquals(testNotificationId.hashCode(), testNotificationId.hashCode());
        }

        @Test
        @DisplayName("다른 클래스 인스턴스로 거짓 반환")
        void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
            assertNotEquals(testNotificationId, testNotificationActionCommentAdded);
        }

        @Test
        @DisplayName("다른 프로퍼티 인스턴스로 거짓 반환")
        void testEquals_givenObjectContainingDifferentProperty_willReturnFalse() {
            assertNotEquals(testNotificationId, NotificationId.generate());
        }
    }
}