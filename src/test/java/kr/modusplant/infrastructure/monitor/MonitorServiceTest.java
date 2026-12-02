package kr.modusplant.infrastructure.monitor;

import kr.modusplant.shared.framework.redis.RedisHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.*;

public class MonitorServiceTest {
    RedisHelper redisHelper = Mockito.mock(RedisHelper.class);
    S3Client s3Client = Mockito.mock(S3Client.class);
    StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);
    MonitorService monitorService = new MonitorService(redisHelper, s3Client, stringRedisTemplate);

    {
        ReflectionTestUtils.setField(monitorService, "bucket", "test-bucket");
    }

    @Nested
    @DisplayName("performBusinessLogic 테스트")
    class PerformBusinessLogicTest {

        @Test
        @DisplayName("true 입력 시 문자열 반환")
        void testPerformBusinessLogic_givenTrue_willReturnString() {
            // given & when
            String result = monitorService.performBusinessLogic(true);

            // then
            assertThat(result).isEqualTo("Business logic executed successfully!");
        }

        @Test
        @DisplayName("false 입력 시 예외 반환")
        void testPerformBusinessLogic_givenFalse_willThrowException() {
            // given & when & then
            assertThatThrownBy(() -> monitorService.performBusinessLogic(false))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Exception occurred during the business logic execution");
        }
    }

    @Nested
    @DisplayName("monitorRedisHelper 테스트")
    class MonitorRedisHelperTest {

        @Test
        @DisplayName("정상 상태에서 문자열 반환")
        void testMonitorRedisHelper_givenNormalState_willReturnString() {
            // when
            String result = monitorService.monitorRedisHelper();

            // then
            verify(redisHelper, times(1))
                    .setString(eq("test-redis-key"), eq("Test String Value"));
            verify(redisHelper, times(1))
                    .setString(eq("test-redis-expire-key-10sec"), contains("10sec"), eq(Duration.ofSeconds(10)));
            verify(redisHelper, times(1))
                    .setString(eq("test-redis-expire-key-1min"), contains("1min"), eq(Duration.ofMinutes(1)));

            assertThat(result).isEqualTo("RedisHelper test executed successfully!");
        }

        @Test
        @DisplayName("RedisHelper 실패 시 예외 반환")
        void testMonitorRedisHelper_givenRedisHelperFailure_willThrowException() {
            // given
            willThrow(new RuntimeException("Redis failure"))
                    .given(redisHelper).setString(eq("test-redis-key"), any());

            // when & then
            assertThatThrownBy(() -> monitorService.monitorRedisHelper())
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Exception occurred during testing the Redis storage");
        }
    }

    @Nested
    @DisplayName("monitorAmazonS3 테스트")
    class MonitorAmazonS3Test {

        @Test
        @DisplayName("정상 응답에서 문자열 반환")
        void testMonitorAmazonS3_givenNormalResponse_willReturnString() {
            // given
            given(s3Client.headBucket(any(HeadBucketRequest.class)))
                    .willReturn(HeadBucketResponse.builder().build());

            // when
            String result = monitorService.monitorAmazonS3();

            // then
            assertThat(result).isEqualTo("Amazon S3 test executed successfully!");
        }

        @Test
        @DisplayName("S3Exception 시 예외 반환")
        void testMonitorAmazonS3_givenS3Exception_willThrowException() {
            // given
            given(s3Client.headBucket(any(HeadBucketRequest.class)))
                    .willThrow(S3Exception.builder().message("Not Found").statusCode(404).build());

            // when & then
            assertThatThrownBy(() -> monitorService.monitorAmazonS3())
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Wasabi health check failed!");
        }

        @Test
        @DisplayName("요청 실패 시 예외 반환")
        void testMonitorAmazonS3_givenRequestFailure_willThrowException() {
            // given
            given(s3Client.headBucket(any(HeadBucketRequest.class)))
                    .willThrow(SdkClientException.create("Connection refused"));

            // when & then
            assertThatThrownBy(() -> monitorService.monitorAmazonS3())
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Exception occurred during testing the Amazon S3 storage!");
        }
    }

    @Nested
    @DisplayName("monitorRedis 테스트")
    class MonitorRedisTest {

        @Test
        @DisplayName("PONG 응답에서 문자열 반환")
        void testMonitorRedis_givenPongResponse_willReturnString() {
            // given
            given(stringRedisTemplate.execute(any(RedisCallback.class))).willReturn("PONG");

            // when
            String result = monitorService.monitorRedis();

            // then
            assertThat(result).isEqualTo("Redis test executed successfully!");
        }

        @Test
        @DisplayName("PONG이 아닌 응답 시 예외 반환")
        void testMonitorRedis_givenNonPongResponse_willThrowException() {
            // given
            given(stringRedisTemplate.execute(any(RedisCallback.class))).willReturn(null);

            // when & then
            assertThatThrownBy(() -> monitorService.monitorRedis())
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Redis health check failed!");
        }

        @Test
        @DisplayName("연결 실패 시 예외 반환")
        void testMonitorRedis_givenConnectionFailure_willThrowException() {
            // given
            given(stringRedisTemplate.execute(any(RedisCallback.class)))
                    .willThrow(new RedisConnectionFailureException("Connection refused"));

            // when & then
            assertThatThrownBy(() -> monitorService.monitorRedis())
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Exception occurred during the Redis health check!");
        }
    }
}
