package kr.modusplant.shared.framework.aws.common.util.task;

import kr.modusplant.shared.framework.aws.task.ImageRemoveTask;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_CONTENT_IMAGE_FILE_KEY;

public interface ImageRemoveTaskTestUtils {
    ImageRemoveTask testImageRemoveTask = ImageRemoveTask.create(TEST_POST_CONTENT_IMAGE_FILE_KEY);
}
