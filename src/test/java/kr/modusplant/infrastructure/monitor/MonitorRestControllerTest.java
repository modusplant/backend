package kr.modusplant.infrastructure.monitor;

import kr.modusplant.shared.library.jackson.DataResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class MonitorRestControllerTest {
    private final MonitorService monitorService = Mockito.mock(MonitorService.class);
    private final MonitorRestController monitorRestController = new MonitorRestController(monitorService);

    @Test
    @DisplayName("정상 비즈니스 로직으로 응답 반환")
    void testMonitorSuccess_givenSuccessfulBusinessLogic_willReturnResponse() {
        // given
        String returnedValue = "Business logic executed successfully!";
        given(monitorService.performBusinessLogic(true)).willReturn(returnedValue);

        // when
        ResponseEntity<DataResponse<String>> responseEntity = monitorRestController.monitorSuccess();

        // then
        assertThat(responseEntity.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseEntity.getBody().getData()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("실패하는 비즈니스 로직으로 예외 반환")
    void testMonitorError_givenFailingBusinessLogic_willThrowException() {
        // given
        given(monitorService.performBusinessLogic(false)).willThrow(new RuntimeException("Exception occurred during the business logic execution!"));

        // when
        RuntimeException runtimeException = assertThrows(RuntimeException.class, monitorRestController::monitorError);

        // then
        assertThat(runtimeException.getMessage()).isEqualTo("Exception occurred during the business logic execution!");
    }

    @Test
    @DisplayName("컨트롤러 오류로 예외 반환")
    void testMonitorErrorController_givenControllerError_willThrowException() {
        // given & when
        RuntimeException runtimeException = assertThrows(RuntimeException.class, monitorRestController::monitorErrorController);

        // then
        assertThat(runtimeException.getMessage()).isEqualTo("Exception occurred on the controller!");
    }

    @Test
    @DisplayName("정상 Redis 호출로 응답 반환")
    void testMonitorRedisHelper_givenSuccessfulRedisCall_willReturnResponse() {
        // given
        String returnedValue = "RedisHelper test executed successfully!";
        given(monitorService.monitorRedisHelper()).willReturn(returnedValue);

        // when
        ResponseEntity<DataResponse<String>> responseEntity = monitorRestController.monitorRedisHelper();

        // then
        assertThat(responseEntity.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseEntity.getBody().getData()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("정상 S3 호출로 응답 반환")
    void testMonitorAmazonS3_givenSuccessfulS3Call_willReturnResponse() {
        // given
        String returnedValue = "Amazon S3 test executed successfully!";
        given(monitorService.monitorAmazonS3()).willReturn(returnedValue);

        // when
        ResponseEntity<DataResponse<String>> responseEntity = monitorRestController.monitorAmazonS3();

        // then
        assertThat(responseEntity.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseEntity.getBody().getData()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("정상 Redis 헬스 체크로 응답 반환")
    void testMonitorRedis_givenSuccessfulRedisHealthCheck_willReturnResponse() {
        // given
        String returnedValue = "Redis test executed successfully!";
        given(monitorService.monitorRedis()).willReturn(returnedValue);

        // when
        ResponseEntity<DataResponse<String>> responseEntity = monitorRestController.monitorRedis();

        // then
        assertThat(responseEntity.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(responseEntity.getBody().getData()).isEqualTo(returnedValue);
    }
}
