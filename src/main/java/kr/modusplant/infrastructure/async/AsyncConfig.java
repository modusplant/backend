package kr.modusplant.infrastructure.async;

import kr.modusplant.infrastructure.async.lifecycle.AsyncExecutorShutdownLifecycle;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.aop.interceptor.SimpleAsyncUncaughtExceptionHandler;
import org.springframework.boot.autoconfigure.context.LifecycleProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static kr.modusplant.shared.constant.AsyncExecutorName.*;

@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    /* 기본 executor(executor 미지정 시) : 플랫폼 스레드 풀 */
    @Override
    public Executor getAsyncExecutor() {
        return asyncDefaultExecutor();
    }

    @Bean(name = ASYNC_DEFAULT_EXECUTOR)
    public ExecutorService asyncDefaultExecutor() {
        return new ThreadPoolExecutor(10, 20, 60, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(50), new CustomizableThreadFactory("async-"));
    }

    // 비동기 예외 처리
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return new SimpleAsyncUncaughtExceptionHandler();
    }

    /* 회원 도메인 전용 executor : 가상 스레드 */
    @Bean(name = MEMBER_DOMAIN_EXECUTOR)
    public ExecutorService memberDomainExecutor() {
        return createVirtualThreadExecutor("virtual-domain-member-");
    }

    /* 게시글 도메인 전용 executor : 가상 스레드 */
    @Bean(name = POST_DOMAIN_EXECUTOR)
    public ExecutorService postDomainExecutor() {
        return createVirtualThreadExecutor("virtual-domain-post-");
    }

    /* 댓글 도메인 전용 executor : 가상 스레드 */
    @Bean(name = COMMENT_DOMAIN_EXECUTOR)
    public ExecutorService commentDomainExecutor() {
        return createVirtualThreadExecutor("virtual-domain-comment-");
    }

    /* 소셜 도메인 전용 executor : 가상 스레드 */
    @Bean(name = SOCIAL_DOMAIN_EXECUTOR)
    public ExecutorService socialDomainExecutor() {
        return createVirtualThreadExecutor("virtual-domain-social-");
    }

    /* 알림 도메인 전용 executor : 가상 스레드 */
    @Bean(name = NOTIFICATION_DOMAIN_EXECUTOR)
    public ExecutorService notificationExecutor() {
        return createVirtualThreadExecutor("virtual-notification-");
    }

    /* AWS 전용 executor : 가상 스레드 */
    @Bean(name = AWS_EXECUTOR)
    public ExecutorService awsExecutor() {
        return createVirtualThreadExecutor("virtual-aws-");
    }

    /* Redis 전용 executor : 가상 스레드 */
    @Bean(name = REDIS_EXECUTOR)
    public ExecutorService redisExecutor() {
        return createVirtualThreadExecutor("virtual-redis-");
    }

    /* JWT 전용 executor : 가상 스레드 */
    @Bean(name = JWT_EXECUTOR)
    public ExecutorService jwtExecutor() {
        return createVirtualThreadExecutor("virtual-jwt-");
    }

    /* 금지된 말 전용 executor : 가상 스레드 */
    @Bean(name = PROHIBITED_WORD_EXECUTOR)
    public ExecutorService prohibitedWordExecutor() {
        return createVirtualThreadExecutor("virtual-prohibited-word-");
    }

    @Bean
    public AsyncExecutorShutdownLifecycle asyncExecutorShutdownLifecycle(LifecycleProperties lifecycleProperties) {
        return new AsyncExecutorShutdownLifecycle(
                // 다른 실행기에 작업을 제출하는 실행기는 그 실행기보다 앞 단계에 두어야, 종료 중에 제출한 작업이 거부되지 않는다.
                List.of(
                        Map.of(PROHIBITED_WORD_EXECUTOR, prohibitedWordExecutor()),
                        Map.of(
                                ASYNC_DEFAULT_EXECUTOR, asyncDefaultExecutor(),
                                MEMBER_DOMAIN_EXECUTOR, memberDomainExecutor(),
                                POST_DOMAIN_EXECUTOR, postDomainExecutor(),
                                COMMENT_DOMAIN_EXECUTOR, commentDomainExecutor(),
                                SOCIAL_DOMAIN_EXECUTOR, socialDomainExecutor(),
                                NOTIFICATION_DOMAIN_EXECUTOR, notificationExecutor(),
                                AWS_EXECUTOR, awsExecutor(),
                                REDIS_EXECUTOR, redisExecutor(),
                                JWT_EXECUTOR, jwtExecutor()
                        )
                ),
                lifecycleProperties.getTimeoutPerShutdownPhase());
    }

    private ExecutorService createVirtualThreadExecutor(String threadNamePrefix) {
        return Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name(threadNamePrefix, 1).factory());
    }
}
