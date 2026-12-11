<<<<<<<< HEAD:src/test/java/kr/modusplant/shared/library/aws/common/util/task/ImagesRemoveTaskTestUtils.java
package kr.modusplant.shared.library.aws.common.util.task;

import kr.modusplant.shared.library.aws.task.ImagesRemoveTask;
========
package kr.modusplant.shared.framework.aws.common.util.task;

import kr.modusplant.shared.framework.aws.task.ImagesRemoveTask;
>>>>>>>> develop:src/test/java/kr/modusplant/shared/framework/aws/common/util/task/ImagesRemoveTaskTestUtils.java

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_CONTENT_IMAGE_FILE_KEYS;

public interface ImagesRemoveTaskTestUtils {
    ImagesRemoveTask testImagesRemoveTask = ImagesRemoveTask.create(TEST_POST_CONTENT_IMAGE_FILE_KEYS);
}
