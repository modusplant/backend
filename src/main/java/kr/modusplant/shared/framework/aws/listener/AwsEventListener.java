package kr.modusplant.shared.framework.aws.listener;

import kr.modusplant.shared.framework.aws.task.ImageRemoveTask;
import kr.modusplant.shared.framework.aws.task.ImagesRemoveTask;
import kr.modusplant.shared.framework.aws.service.AmazonS3Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import static kr.modusplant.shared.constant.AsyncExecutorName.AWS_EXECUTOR;

@Component
@RequiredArgsConstructor
@Slf4j
public class AwsEventListener {
    private final AmazonS3Service amazonS3Service;

    @Async(AWS_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleImageRemove(ImageRemoveTask task) {
        try {
            amazonS3Service.deleteFile(task.getImageFileKey());
        } catch (Exception e) {
            log.error("[AWS] S3 파일 이미지 제거 실패 - imageFileKey = {}", task.getImageFileKey(), e);
        }
    }

    @Async(AWS_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleImageRemove(ImagesRemoveTask task) {
        try {
            amazonS3Service.deleteFiles(task.getImageFileKeys());
        } catch (Exception e) {
            log.error("[AWS] S3 파일 이미지 제거 실패 - imageFileKeys = {}", task.getImageFileKeys(), e);
        }
    }
}
