package kr.modusplant.shared.library.aws.service;

import kr.modusplant.shared.enums.ImageContentType;
import kr.modusplant.shared.enums.VideoContentType;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.UnsupportedFileException;
import kr.modusplant.shared.library.aws.exception.NotFoundFileKeyOnS3Exception;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.INPUT_OUT_OF_RANGE;

@Service
public class AmazonS3Service {
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final S3Presigner uploadS3Presigner;

    public AmazonS3Service(S3Client s3Client,
                           S3Presigner s3Presigner,
                           @Qualifier("uploadS3Presigner") S3Presigner uploadS3Presigner) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.uploadS3Presigner = uploadS3Presigner;
    }

    @Value("${cloud.wasabi.s3.bucket}")
    private String bucket;

    @Value("${spring.profiles.active:local}")
    private String profile;

    @Value("${minio.public-endpoint:#{null}}")
    private String devPublicEndpoint;

    public void uploadFile(MultipartFile file, String fileKey) throws IOException {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(fileKey)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(file.getBytes()));
    }

    public void uploadFile(byte[] bytes, String fileKey, String contentType) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(fileKey)
                .contentType(contentType)
                .contentLength((long) bytes.length)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(bytes));
    }

    public byte[] downloadFile(String fileKey) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(fileKey)
                .build();

        try {
            return s3Client.getObjectAsBytes(request).asByteArray();
        } catch (NoSuchKeyException e) {
            throw new NotFoundFileKeyOnS3Exception();
        }
    }

    public void deleteFile(String fileKey) {
        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(fileKey)
                .build();

        s3Client.deleteObject(request);
    }

    public void deleteFiles(List<String> fileKeys) {
        int batchSize = 1000;       // S3 API는 단일 요청당 최대 1,000개까지 파일 삭제를 지원
        int fileKeySize = fileKeys.size();
        for (int i = 0; i < fileKeySize; i += batchSize) {
            List<String> subList = fileKeys.subList(i, Math.min(i + batchSize, fileKeySize));

            List<ObjectIdentifier> objectIdentifiers = subList.stream()
                    .map(fileKey -> ObjectIdentifier.builder().key(fileKey).build())
                    .collect(Collectors.toList());

            DeleteObjectsRequest request = DeleteObjectsRequest.builder()
                    .bucket(bucket)
                    .delete(Delete.builder().objects(objectIdentifiers).build())
                    .build();

            s3Client.deleteObjects(request);
        }
    }

    public String generateGetPresignedUrl(String fileKey) {
        if (profile.equals("dev")){
            return String.format("%s/%s/%s", devPublicEndpoint, bucket, fileKey);
        }
        return getPresignedUrl(fileKey);
    }

    private String getPresignedUrl(String fileKey) {
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofHours(168))
                .getObjectRequest(req -> req
                        .bucket(bucket)
                        .key(fileKey))
                .build();

        PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);
        return presignedRequest.url().toString();
    }

    public String generatePutPresignedUrl(String fileKey, String contentType) {
        List<String> imageExtensionValues = ImageContentType.getImageExtensionValues(contentType);
        if (imageExtensionValues.isEmpty()) {
            throw new UnsupportedFileException();
        }
        if (!imageExtensionValues.contains(StringUtils.substringAfterLast(fileKey, ".").toLowerCase(Locale.ROOT))) {
            throw new InvalidValueException(INPUT_OUT_OF_RANGE, List.of("fileKey", "contentType"));
        }

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(10))
                .putObjectRequest(req -> req
                        .bucket(bucket)
                        .key(fileKey)
                        .contentType(contentType))
                .build();

        PresignedPutObjectRequest presignedPutObjectRequest = uploadS3Presigner.presignPutObject(presignRequest);
        return presignedPutObjectRequest.url().toString();
    }

    public String generateVideoPutPresignedUrl(String fileKey, String contentType) {
        VideoContentType videoContentType = VideoContentType.fromMimeType(contentType);
        if (!videoContentType.getExtension().getValue().equals(StringUtils.substringAfterLast(fileKey, "."))) {
            throw new InvalidValueException(INPUT_OUT_OF_RANGE, List.of("fileKey", "contentType"));
        }

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(10))
                .putObjectRequest(req -> req
                        .bucket(bucket)
                        .key(fileKey)
                        .contentType(contentType))
                .build();

        PresignedPutObjectRequest presignedPutObjectRequest = uploadS3Presigner.presignPutObject(presignRequest);
        return presignedPutObjectRequest.url().toString();
    }

    public boolean checkIfFileExists(String fileKey) {
        HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(bucket)
                .key(fileKey)
                .build();

        try {
            s3Client.headObject(request);
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        }
    }
}
