<<<<<<<< HEAD:src/test/java/kr/modusplant/shared/library/aws/common/util/task/ImageRemoveTaskTestUtils.java
package kr.modusplant.shared.library.aws.common.util.task;

import kr.modusplant.shared.library.aws.task.ImageRemoveTask;
========
package kr.modusplant.shared.framework.aws.common.util.task;

import kr.modusplant.shared.framework.aws.task.ImageRemoveTask;
>>>>>>>> develop:src/test/java/kr/modusplant/shared/framework/aws/common/util/task/ImageRemoveTaskTestUtils.java

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_CONTENT_IMAGE_FILE_KEY;

public interface ImageRemoveTaskTestUtils {
    ImageRemoveTask testImageRemoveTask = ImageRemoveTask.create(TEST_POST_CONTENT_IMAGE_FILE_KEY);
}
