package kr.modusplant.shared.library.aws.service;

import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.UnsupportedFileException;
import kr.modusplant.shared.library.aws.exception.NotFoundFileKeyOnS3Exception;
import kr.modusplant.shared.library.aws.exception.enums.AWSErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.IOException;
import java.net.URI;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.INPUT_OUT_OF_RANGE;
import static kr.modusplant.shared.exception.enums.GeneralErrorCode.UNSUPPORTED_FILE;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class AmazonS3ServiceTest {
    private S3Client s3Client;
    private S3Presigner s3Presigner;
    private S3Presigner uploadS3Presigner;
    private AmazonS3Service amazonS3Service;

    private static final String ENDPOINT = "https://test-endpoint";
    private static final String BUCKET_NAME = "test-bucket";

    @BeforeEach
    void setUp() {
        s3Client = mock(S3Client.class);
        s3Presigner = mock(S3Presigner.class);
        uploadS3Presigner = mock(S3Presigner.class);
        amazonS3Service = new AmazonS3Service(s3Client, s3Presigner, uploadS3Presigner);
        ReflectionTestUtils.setField(amazonS3Service, "bucket", BUCKET_NAME);
        ReflectionTestUtils.setField(amazonS3Service, "profile", "prod");
    }

    @Test
    @DisplayName("유효한 파일로 S3 객체 업로드 활동 수행")
    void testUploadFile_givenValidFile_willPutObjectToS3() throws IOException {
        // given
        MultipartFile multipartFile = mock(MultipartFile.class);
        String fileKey = "test-file-key";
        byte[] fileContent = "test-content".getBytes();

        given(multipartFile.getContentType()).willReturn("image/jpeg");
        given(multipartFile.getSize()).willReturn((long) fileContent.length);
        given(multipartFile.getBytes()).willReturn(fileContent);

        // when
        amazonS3Service.uploadFile(multipartFile, fileKey);

        // then
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client, times(1)).putObject(requestCaptor.capture(), any(RequestBody.class));
        PutObjectRequest actualRequest = requestCaptor.getValue();

        assertThat(actualRequest.bucket()).isEqualTo(BUCKET_NAME);
        assertThat(actualRequest.key()).isEqualTo(fileKey);
        assertThat(actualRequest.contentType()).isEqualTo("image/jpeg");
        assertThat(actualRequest.contentLength()).isEqualTo(fileContent.length);
    }

    @Test
    @DisplayName("유효한 파일 키로 바이트 배열 반환")
    void testDownloadFile_givenValidFileKey_willReturnByteArray() {
        // given
        String fileKey = "test-file-key";
        byte[] fileContent = "test-download-content".getBytes();
        GetObjectResponse response = GetObjectResponse.builder()
                .contentType("application/json")
                .contentLength(100L)
                .build();
        ResponseBytes<GetObjectResponse> objectBytes = ResponseBytes.fromByteArray(response, fileContent);
        given(s3Client.getObjectAsBytes(any(GetObjectRequest.class))).willReturn(objectBytes);

        // when
        byte[] result = amazonS3Service.downloadFile(fileKey);

        // then
        assertThat(result).isEqualTo(fileContent);
        verify(s3Client, times(1)).getObjectAsBytes(any(GetObjectRequest.class));
    }

    @Test
    @DisplayName("존재하지 않는 파일 키로 예외 반환")
    void testDownloadFile_givenNotFoundFileKey_willThrowException() {
        // given
        String fileKey = "test-file-key";

        given(s3Client.getObjectAsBytes(any(GetObjectRequest.class))).willThrow(NoSuchKeyException.class);

        // when
        NotFoundFileKeyOnS3Exception exception = assertThrows(NotFoundFileKeyOnS3Exception.class,
                () -> amazonS3Service.downloadFile(fileKey));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(AWSErrorCode.NOT_FOUND_FILE_KEY_ON_S3);
    }

    @Test
    @DisplayName("유효한 파일 키로 S3 객체 삭제 활동 수행")
    void testDeleteFile_givenValidFileKey_willDeleteObjectFromS3() {
        // given
        String fileKey = "test-file-key";

        // when
        amazonS3Service.deleteFile(fileKey);

        // then
        ArgumentCaptor<DeleteObjectRequest> requestCaptor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client, times(1)).deleteObject(requestCaptor.capture());

        DeleteObjectRequest actualRequest = requestCaptor.getValue();
        assertThat(actualRequest.bucket()).isEqualTo(BUCKET_NAME);
        assertThat(actualRequest.key()).isEqualTo(fileKey);
    }

    @Test
    @DisplayName("파일 키로 문자열 반환")
    void testGenerateGetPresignedUrl_givenFileKey_willReturnString() throws Exception {
        // given
        String fileKey = "test-file-key";
        String expected = ENDPOINT + "/" + BUCKET_NAME + "/" + fileKey;
        PresignedGetObjectRequest mockPresignedRequest = mock(PresignedGetObjectRequest.class);
        given(mockPresignedRequest.url()).willReturn(URI.create(expected).toURL());
        given(s3Presigner.presignGetObject(any(GetObjectPresignRequest.class))).willReturn(mockPresignedRequest);

        // when
        String result = amazonS3Service.generateGetPresignedUrl(fileKey);

        // then
        assertThat(result).isEqualTo(expected);
        verify(s3Presigner, times(1)).presignGetObject(any(GetObjectPresignRequest.class));
    }

    @Test
    @DisplayName("개발 환경에서 파일 키로 서명되지 않은 문자열 반환")
    void testGenerateGetPresignedUrl_givenFileKeyOnDevProfile_willReturnUnsignedString() {
        // given
        String fileKey = "test-file-key";
        String expected = ENDPOINT + "/" + BUCKET_NAME + "/" + fileKey;
        ReflectionTestUtils.setField(amazonS3Service, "profile", "dev");
        ReflectionTestUtils.setField(amazonS3Service, "devPublicEndpoint", ENDPOINT);

        // when
        String result = amazonS3Service.generateGetPresignedUrl(fileKey);

        // then
        assertThat(result).isEqualTo(expected);
        verify(s3Presigner, never()).presignGetObject(any(GetObjectPresignRequest.class));
    }

    @Test
    @DisplayName("파일 키와 contentType으로 문자열 반환")
    void testGeneratePutPresignedUrl_givenFileKeyAndContentType_willReturnString() throws Exception {
        // given
        String fileKey = "test-file-key.jpeg";
        String contentType = "image/jpeg";
        String expected = ENDPOINT + "/" + BUCKET_NAME + "/" + fileKey;
        PresignedPutObjectRequest mockPresignedRequest = mock(PresignedPutObjectRequest.class);
        given(mockPresignedRequest.url()).willReturn(URI.create(expected).toURL());
        given(uploadS3Presigner.presignPutObject(any(PutObjectPresignRequest.class))).willReturn(mockPresignedRequest);

        // when
        String result = amazonS3Service.generatePutPresignedUrl(fileKey, contentType);

        // then
        assertThat(result).isEqualTo(expected);
        verify(uploadS3Presigner, times(1)).presignPutObject(any(PutObjectPresignRequest.class));
        verify(s3Presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }

    @Test
    @DisplayName("대문자 확장자를 가진 파일 키와 contentType으로 문자열 반환")
    void testGeneratePutPresignedUrl_givenFileKeyWithUpperCaseExtension_willReturnString() throws Exception {
        // given
        String fileKey = "test-file-key.HEIC";
        String expected = ENDPOINT + "/" + BUCKET_NAME + "/" + fileKey;
        PresignedPutObjectRequest mockPresignedRequest = mock(PresignedPutObjectRequest.class);
        given(mockPresignedRequest.url()).willReturn(URI.create(expected).toURL());
        given(uploadS3Presigner.presignPutObject(any(PutObjectPresignRequest.class))).willReturn(mockPresignedRequest);

        // when
        String result = amazonS3Service.generatePutPresignedUrl(fileKey, "image/heic");

        // then
        assertThat(result).isEqualTo(expected);
        ArgumentCaptor<PutObjectPresignRequest> captor = ArgumentCaptor.forClass(PutObjectPresignRequest.class);
        verify(uploadS3Presigner, times(1)).presignPutObject(captor.capture());
        assertThat(captor.getValue().putObjectRequest().key()).isEqualTo(fileKey);
    }

    @Test
    @DisplayName("범위를 벗어나는 contentType으로 예외 반환")
    void testGeneratePutPresignedUrl_givenFileKeyAndContentTypeOutOfRange_willThrowException() {
        // given & when
        InvalidValueException invalidValueException =
                assertThrows(InvalidValueException.class,
                        () -> amazonS3Service.generatePutPresignedUrl("test-file-key.png", "image/jpeg"));

        // then
        assertThat(invalidValueException.getErrorCode()).isEqualTo(INPUT_OUT_OF_RANGE);
    }

    @Test
    @DisplayName("지원되지 않는 이미지 contentType으로 예외 반환")
    void testGeneratePutPresignedUrl_givenUnsupportedContentType_willThrowException() {
        // given & when
        UnsupportedFileException exception = assertThrows(UnsupportedFileException.class,
                () -> amazonS3Service.generatePutPresignedUrl("test-file-key.png", "image/gif"));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(UNSUPPORTED_FILE);
        verify(uploadS3Presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }

    @Test
    @DisplayName("바이트 배열로 S3 객체 업로드 활동 수행")
    void testUploadFile_givenBytes_willPutObjectToS3() {
        // given
        String fileKey = "record/test/video.mp4";
        byte[] fileContent = "video-content".getBytes();

        // when
        amazonS3Service.uploadFile(fileContent, fileKey, "video/mp4");

        // then
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        verify(s3Client, times(1)).putObject(requestCaptor.capture(), bodyCaptor.capture());
        PutObjectRequest actualRequest = requestCaptor.getValue();

        assertThat(actualRequest.bucket()).isEqualTo(BUCKET_NAME);
        assertThat(actualRequest.key()).isEqualTo(fileKey);
        assertThat(actualRequest.contentType()).isEqualTo("video/mp4");
        assertThat(actualRequest.contentLength()).isEqualTo(fileContent.length);
        assertThat(bodyCaptor.getValue().optionalContentLength()).isEqualTo(java.util.Optional.of((long) fileContent.length));
    }

    @Test
    @DisplayName("mp4 파일 키와 contentType으로 문자열 반환")
    void testGenerateVideoPutPresignedUrl_givenMp4KeyAndContentType_willReturnString() throws Exception {
        // given
        String fileKey = "record/test/video.mp4";
        String expected = ENDPOINT + "/" + BUCKET_NAME + "/" + fileKey;
        PresignedPutObjectRequest mockPresignedRequest = mock(PresignedPutObjectRequest.class);
        given(mockPresignedRequest.url()).willReturn(URI.create(expected).toURL());
        given(uploadS3Presigner.presignPutObject(any(PutObjectPresignRequest.class))).willReturn(mockPresignedRequest);

        // when
        String result = amazonS3Service.generateVideoPutPresignedUrl(fileKey, "video/mp4");

        // then
        assertThat(result).isEqualTo(expected);
        ArgumentCaptor<PutObjectPresignRequest> captor = ArgumentCaptor.forClass(PutObjectPresignRequest.class);
        verify(uploadS3Presigner, times(1)).presignPutObject(captor.capture());
        verify(s3Presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
        PutObjectPresignRequest presignRequest = captor.getValue();
        assertThat(presignRequest.signatureDuration()).isEqualTo(java.time.Duration.ofMinutes(10));
        assertThat(presignRequest.putObjectRequest().bucket()).isEqualTo(BUCKET_NAME);
        assertThat(presignRequest.putObjectRequest().key()).isEqualTo(fileKey);
        assertThat(presignRequest.putObjectRequest().contentType()).isEqualTo("video/mp4");
    }

    @Test
    @DisplayName("mov 파일 키와 quicktime contentType으로 문자열 반환")
    void testGenerateVideoPutPresignedUrl_givenMovKeyAndQuicktime_willReturnString() throws Exception {
        // given
        String fileKey = "record/test/video.mov";
        String expected = ENDPOINT + "/" + BUCKET_NAME + "/" + fileKey;
        PresignedPutObjectRequest mockPresignedRequest = mock(PresignedPutObjectRequest.class);
        given(mockPresignedRequest.url()).willReturn(URI.create(expected).toURL());
        given(uploadS3Presigner.presignPutObject(any(PutObjectPresignRequest.class))).willReturn(mockPresignedRequest);

        // when
        String result = amazonS3Service.generateVideoPutPresignedUrl(fileKey, "video/quicktime");

        // then
        assertThat(result).isEqualTo(expected);
    }

    @Test
    @DisplayName("확장자와 불일치하는 영상 contentType으로 예외 반환")
    void testGenerateVideoPutPresignedUrl_givenExtensionMismatch_willThrowException() {
        // given & when
        InvalidValueException exception = assertThrows(InvalidValueException.class,
                () -> amazonS3Service.generateVideoPutPresignedUrl("record/test/video.mov", "video/mp4"));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(INPUT_OUT_OF_RANGE);
        verify(uploadS3Presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }

    @Test
    @DisplayName("지원되지 않는 영상 contentType으로 예외 반환")
    void testGenerateVideoPutPresignedUrl_givenUnsupportedContentType_willThrowException() {
        // given & when
        InvalidValueException exception = assertThrows(InvalidValueException.class,
                () -> amazonS3Service.generateVideoPutPresignedUrl("record/test/video.webm", "video/webm"));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(UNSUPPORTED_FILE);
        verify(uploadS3Presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }
}
