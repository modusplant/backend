package kr.modusplant.shared.framework.aws.common.util.task;

import kr.modusplant.shared.framework.aws.task.ImagesRemoveTask;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_CONTENT_IMAGE_FILE_KEYS;

public interface ImagesRemoveTaskTestUtils {
    ImagesRemoveTask testImagesRemoveTask = ImagesRemoveTask.create(TEST_POST_CONTENT_IMAGE_FILE_KEYS);
}
