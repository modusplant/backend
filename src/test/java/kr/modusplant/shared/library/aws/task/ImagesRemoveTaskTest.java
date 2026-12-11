<<<<<<<< HEAD:src/test/java/kr/modusplant/shared/library/aws/task/ImagesRemoveTaskTest.java
package kr.modusplant.shared.library.aws.task;
========
package kr.modusplant.shared.framework.aws.task;
>>>>>>>> develop:src/test/java/kr/modusplant/shared/framework/aws/task/ImagesRemoveTaskTest.java

import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.library.aws.exception.enums.AWSErrorCode;
import kr.modusplant.shared.library.aws.task.ImagesRemoveTask;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImagesRemoveTaskTest {
    @Nested
    @DisplayName("create 테스트")
    class CreateTest {
        @Test
        @DisplayName("imageFileKeys가 null일 때 오류 발생")
        void testCreate_givenNullImageFileKeys_willThrowException() {
            // given & when
            InvalidValueException invalidValueException = assertThrows(InvalidValueException.class, () ->
                    ImagesRemoveTask.create(null));

            // then
            assertThat(invalidValueException.getErrorCode()).isEqualTo(AWSErrorCode.NOT_FOUND_IMAGE_FILE_KEYS);
        }

        @Test
        @DisplayName("imageFileKeys가 비어 있을 때 오류 발생")
        void testCreate_givenEmptyImageFileKeys_willThrowException() {
            // given & when
            InvalidValueException invalidValueException = assertThrows(InvalidValueException.class, () ->
                    ImagesRemoveTask.create(List.of()));

            // then
            assertThat(invalidValueException.getErrorCode()).isEqualTo(AWSErrorCode.NOT_FOUND_IMAGE_FILE_KEYS);
        }
    }
}