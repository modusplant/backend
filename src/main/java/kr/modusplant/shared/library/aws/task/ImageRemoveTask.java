<<<<<<<< HEAD:src/main/java/kr/modusplant/shared/library/aws/task/ImageRemoveTask.java
package kr.modusplant.shared.library.aws.task;
========
package kr.modusplant.shared.framework.aws.task;
>>>>>>>> develop:src/main/java/kr/modusplant/shared/framework/aws/task/ImageRemoveTask.java

import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.library.aws.exception.enums.AWSErrorCode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ImageRemoveTask {
    private final String imageFileKey;

    public static ImageRemoveTask create(String imageFileKey) {
        if (StringUtils.isBlank(imageFileKey)) {
            throw new InvalidValueException(AWSErrorCode.NOT_FOUND_IMAGE_FILE_KEY, "imageFileKey");
        } else {
            return new ImageRemoveTask(imageFileKey);
        }
    }
}
