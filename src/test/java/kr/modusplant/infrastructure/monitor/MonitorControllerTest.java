package kr.modusplant.infrastructure.monitor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class MonitorControllerTest {
    private final MonitorService monitorService = Mockito.mock(MonitorService.class);
    private final MonitorController monitorController = new MonitorController(monitorService);

    @Test
    @DisplayName("정상 비즈니스 로직으로 문자열 반환")
    void testMonitorSuccess_givenSuccessfulBusinessLogic_willReturnString() {
        // given & when
        String returnedValue = "Business logic executed successfully!";
        given(monitorService.performBusinessLogic(true)).willReturn(returnedValue);

        // then
        assertThat(monitorController.monitorSuccess()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("실패하는 비즈니스 로직으로 예외 반환")
    void testMonitorError_givenFailingBusinessLogic_willThrowException() {
        // given
        given(monitorService.performBusinessLogic(false)).willThrow(new RuntimeException("Exception occurred during the business logic execution!"));

        // when
        RuntimeException runtimeException = assertThrows(RuntimeException.class, monitorController::monitorError);

        // then
        assertThat(runtimeException.getMessage()).isEqualTo("Exception occurred during the business logic execution!");
    }

    @Test
    @DisplayName("컨트롤러 오류로 예외 반환")
    void testMonitorErrorController_givenControllerError_willThrowException() {
        // given & when
        RuntimeException runtimeException = assertThrows(RuntimeException.class, monitorController::monitorErrorController);

        // then
        assertThat(runtimeException.getMessage()).isEqualTo("Exception occurred on the controller!");
    }

    @Test
    @DisplayName("정상 Redis 호출로 문자열 반환")
    void testMonitorRedisHelper_givenSuccessfulRedisCall_willReturnString() {
        // given & when
        String returnedValue = "RedisHelper test executed successfully!";
        given(monitorService.monitorRedisHelper()).willReturn(returnedValue);

        // then
        assertThat(monitorController.monitorRedisHelper()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("정상 S3 호출로 문자열 반환")
    void testMonitorAmazonS3_givenSuccessfulS3Call_willReturnString() {
        // given & when
        String returnedValue = "Amazon S3 test executed successfully!";
        given(monitorService.monitorAmazonS3()).willReturn(returnedValue);

        // then
        assertThat(monitorController.monitorAmazonS3()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("정상 Redis 헬스 체크로 문자열 반환")
    void testMonitorRedis_givenSuccessfulRedisHealthCheck_willReturnString() {
        // given & when
        String returnedValue = "Redis test executed successfully!";
        given(monitorService.monitorRedis()).willReturn(returnedValue);

        // then
        assertThat(monitorController.monitorRedis()).isEqualTo(returnedValue);
    }
}
