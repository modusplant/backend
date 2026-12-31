package kr.modusplant.domains.record.adapter.controller;

import kr.modusplant.domains.record.domain.aggregate.PlantRecord;
import kr.modusplant.domains.record.domain.enums.RecordStatus;
import kr.modusplant.domains.record.usecase.port.repository.PlantRecordRepository;
import kr.modusplant.domains.record.usecase.request.RecordCreateRequest;
import kr.modusplant.domains.record.usecase.response.RecordCreateResponse;
import kr.modusplant.infrastructure.jwt.model.UploadTokenClaims;
import kr.modusplant.infrastructure.jwt.provider.JwtTokenProvider;
import kr.modusplant.shared.library.aws.service.AmazonS3Service;
import kr.modusplant.shared.library.aws.service.PendingFileService;
import kr.modusplant.shared.library.ffmpeg.model.VideoProbeResult;
import kr.modusplant.shared.library.ffmpeg.service.VideoProbeService;
import kr.modusplant.shared.library.ffmpeg.service.VideoThumbnailService;
import kr.modusplant.shared.library.ffmpeg.service.VideoTranscodeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.Consumer;

import static kr.modusplant.domains.record.common.constant.RecordConstant.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.verify;

class RecordControllerTest {
    private final AmazonS3Service amazonS3Service = Mockito.mock(AmazonS3Service.class);
    private final JwtTokenProvider jwtTokenProvider = Mockito.mock(JwtTokenProvider.class);
    private final PendingFileService pendingFileService = Mockito.mock(PendingFileService.class);
    private final VideoProbeService videoProbeService = Mockito.mock(VideoProbeService.class);
    private final VideoThumbnailService videoThumbnailService = Mockito.mock(VideoThumbnailService.class);
    private final VideoTranscodeService videoTranscodeService = Mockito.mock(VideoTranscodeService.class);
    private final PlantRecordRepository plantRecordRepository = Mockito.mock(PlantRecordRepository.class);
    private final TransactionTemplate transactionTemplate = Mockito.mock(TransactionTemplate.class);
    private final RecordController recordController = new RecordController(amazonS3Service, jwtTokenProvider,
            pendingFileService, videoProbeService, videoThumbnailService, videoTranscodeService,
            plantRecordRepository, transactionTemplate);

    @Test
    @DisplayName("업로드된 영상이 주어지면 createRecord로 RecordCreateResponse 반환")
    void testCreateRecord_givenUploadedVideo_willReturnRecordCreateResponse() throws IOException {
        // given
        UUID memberId = UUID.randomUUID();
        RecordCreateRequest request = Mockito.mock(RecordCreateRequest.class);
        UploadTokenClaims claims = Mockito.mock(UploadTokenClaims.class);
        VideoProbeResult probe = Mockito.mock(VideoProbeResult.class);
        given(request.uploadToken()).willReturn(TEST_RECORD_UPLOAD_TOKEN);
        given(request.description()).willReturn(TEST_RECORD_DESCRIPTION);
        given(jwtTokenProvider.getUploadTokenClaims(TEST_RECORD_UPLOAD_TOKEN)).willReturn(claims);
        given(claims.recordId()).willReturn(TEST_RECORD_ULID);
        given(claims.memberId()).willReturn(memberId);
        given(claims.videoKey()).willReturn(TEST_RECORD_VIDEO_KEY);
        given(claims.originalFilename()).willReturn(TEST_RECORD_ORIGINAL_FILENAME);
        given(amazonS3Service.checkIfFileExists(TEST_RECORD_VIDEO_KEY)).willReturn(true);
        given(amazonS3Service.downloadFile(TEST_RECORD_VIDEO_KEY)).willReturn(new byte[]{1});
        given(videoProbeService.probe(any())).willReturn(probe);
        given(probe.durationSeconds()).willReturn(2.5);
        given(probe.videoCodec()).willReturn("h264");
        willAnswer(invocation -> Files.write(invocation.<Path>getArgument(1), new byte[]{1}))
                .given(videoTranscodeService).remuxToMp4(any(), any());
        willAnswer(invocation -> Files.write(invocation.<Path>getArgument(1), new byte[]{1}))
                .given(videoThumbnailService).extractThumbnail(any(), any());
        willAnswer(invocation -> {
            invocation.<Consumer<TransactionStatus>>getArgument(0).accept(Mockito.mock(TransactionStatus.class));
            return null;
        }).given(transactionTemplate).executeWithoutResult(any());

        // when
        RecordCreateResponse result = recordController.createRecord(memberId, request);

        // then
        assertThat(result).isEqualTo(new RecordCreateResponse(TEST_RECORD_ULID));
        ArgumentCaptor<PlantRecord> plantRecordCaptor = ArgumentCaptor.forClass(PlantRecord.class);
        verify(plantRecordRepository).save(plantRecordCaptor.capture());
        assertThat(plantRecordCaptor.getValue().getStatus()).isEqualTo(RecordStatus.PUBLISHED);
    }
}
