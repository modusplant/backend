<<<<<<<< HEAD:src/main/java/kr/modusplant/shared/library/aws/task/ImagesRemoveTask.java
package kr.modusplant.shared.library.aws.task;
========
package kr.modusplant.shared.framework.aws.task;
>>>>>>>> develop:src/main/java/kr/modusplant/shared/framework/aws/task/ImagesRemoveTask.java

import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.library.aws.exception.enums.AWSErrorCode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.util.CollectionUtils;

import java.util.List;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ImagesRemoveTask {
    private final List<String> imageFileKeys;

    public static ImagesRemoveTask create(List<String> imageFileKeys) {
        if (CollectionUtils.isEmpty(imageFileKeys)) {
            throw new InvalidValueException(AWSErrorCode.NOT_FOUND_IMAGE_FILE_KEYS, "imageFileKeys");
        } else {
            return new ImagesRemoveTask(imageFileKeys);
        }
    }
}
