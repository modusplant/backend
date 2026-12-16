package kr.modusplant.infrastructure.monitor;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.modusplant.shared.library.jackson.DataResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "모니터링 API(관리자 전용)", description = "정상적으로 로깅 및 예외 처리가 이루어지는지 모니터링하기 위한 API 입니다.")
@RestController
@RequestMapping("/api/admin/v1/monitor")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ADMIN')")
@SecurityRequirement(name = HttpHeaders.AUTHORIZATION)
public class MonitorRestController {

    private final MonitorService monitorService;

    @Operation(
            summary = "성공적인 비즈니스 로직 실행",
            description = "비즈니스 로직을 정상적으로 실행합니다."
    )
    @GetMapping("/monitor-success")
    public ResponseEntity<DataResponse<String>> monitorSuccess() {
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(monitorService.performBusinessLogic(true))); // 정상 흐름
    }

    @Operation(
            summary = "예외가 발생하는 비즈니스 로직 실행",
            description = "비즈니스 로직을 실행하다가 예외가 발생합니다."
    )
    @GetMapping("/monitor-error")
    public void monitorError() {
        monitorService.performBusinessLogic(false);
    }

    @Operation(
            summary = "컨트롤러에서 예외가 발생하는 실행",
            description = "컨트롤러에서 예외가 발생합니다."
    )
    @GetMapping("/monitor-error-controller")
    public void monitorErrorController() {
        throw new RuntimeException("Exception occurred on the controller!"); // 예외 발생
    }

    @Operation(
            summary = "Redis 헬스 체크 및 지연 측정",
            description = "Redis 서버로 PING 명령을 보냅니다."
    )
    @GetMapping("/monitor-redis-health")
    public ResponseEntity<DataResponse<String>> monitorRedis() {
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(monitorService.monitorRedis()));
    }

    @Operation(
            summary = "Redis 헬퍼 실행",
            description = "Redis 저장소에 RedisHelper를 사용하여 저장합니다."
    )
    @GetMapping("/monitor-redis")
    public ResponseEntity<DataResponse<String>> monitorRedisHelper() {
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(monitorService.monitorRedisHelper()));
    }

    @Operation(
            summary = "Amazon S3 헬스 체크 및 지연 측정",
            description = "Amazon S3의 헬스 체크 엔드포인트로 요청을 보냅니다."
    )
    @GetMapping("/monitor-amazon-s3-health")
    public ResponseEntity<DataResponse<String>> monitorAmazonS3() {
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(monitorService.monitorAmazonS3()));
    }
}
