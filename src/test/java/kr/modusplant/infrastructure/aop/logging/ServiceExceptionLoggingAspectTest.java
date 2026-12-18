package kr.modusplant.infrastructure.aop.logging;

import jakarta.servlet.http.HttpServletRequest;
import kr.modusplant.infrastructure.aop.logging.fixture.ServiceExceptionTestFixture.BizErrorTestService;
import kr.modusplant.infrastructure.aop.logging.fixture.ServiceExceptionTestFixture.ServiceExceptionTestController;
import kr.modusplant.infrastructure.aop.logging.fixture.ServiceExceptionTestFixture.SysErrorTestService;
import kr.modusplant.shared.exception.BusinessException;
import nl.altindag.log.LogCaptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class ServiceExceptionLoggingAspectTest {
    private final HttpServletRequest request = Mockito.mock(HttpServletRequest.class);

    private final ServiceExceptionTestController controller = createAdvisedTarget(
            new ServiceExceptionTestController(
                    createAdvisedTarget(new SysErrorTestService(), new ServiceExceptionLoggingAspect()),
                    createAdvisedTarget(new BizErrorTestService(), new ServiceExceptionLoggingAspect())),
            new ApiLoggingAspect());

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private void bindRequest(String uri) {
        given(request.getMethod()).willReturn("GET");
        given(request.getRequestURI()).willReturn(uri);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private static <T> T createAdvisedTarget(T target, Object... aspects) {
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(target);
        proxyFactory.setProxyTargetClass(true);
        for (Object aspect : aspects) {
            proxyFactory.addAspect(aspect);
        }
        return proxyFactory.getProxy();
    }

    @Test
    @DisplayName("서비스 RuntimeException 발생 시 SYS ERROR 로그 기록 활동 수행")
    void testServiceLogException_givenRuntimeException_willWriteSysErrorLog() {
        // given
        bindRequest("/test/monitor/sys-error");

        try (LogCaptor logCaptor = LogCaptor.forClass(ServiceExceptionLoggingAspect.class)) {
            // when
            assertThrows(RuntimeException.class, controller::sysError);

            // then
            assertThat(logCaptor.getErrorLogs()).anyMatch(log -> log.contains("[SYS ERROR]")
                    && log.contains("method=throwSysError")
                    && log.contains("exception=RuntimeException")
                    && log.contains("httpMethod=GET")
                    && log.contains("uri=/test/monitor/sys-error"));
        }
    }

    @Test
    @DisplayName("서비스 BusinessException 발생 시 BIZ ERROR 로그 기록 활동 수행")
    void testServiceLogException_givenBusinessException_willWriteBizErrorLog() {
        // given
        bindRequest("/test/monitor/biz-error");

        try (LogCaptor logCaptor = LogCaptor.forClass(ServiceExceptionLoggingAspect.class)) {
            // when
            assertThrows(BusinessException.class, controller::bizError);

            // then
            assertThat(logCaptor.getErrorLogs()).anyMatch(log -> log.contains("[BIZ ERROR]")
                    && log.contains("errorCode=internal_server_error")
                    && log.contains("method=throwBizError")
                    && log.contains("exception=BusinessException")
                    && log.contains("httpMethod=GET")
                    && log.contains("uri=/test/monitor/biz-error"));
        }
    }

    @Test
    @DisplayName("cause 포함 BusinessException 발생 시 causeMessage 포함 BIZ ERROR 로그 기록 활동 수행")
    void testServiceLogException_givenBusinessExceptionWithCause_willWriteBizErrorLogWithCauseMessage() {
        // given
        bindRequest("/test/monitor/biz-error-with-cause");

        try (LogCaptor logCaptor = LogCaptor.forClass(ServiceExceptionLoggingAspect.class)) {
            // when
            assertThrows(BusinessException.class, controller::bizErrorWithCause);

            // then
            assertThat(logCaptor.getErrorLogs()).anyMatch(log -> log.contains("[BIZ ERROR]")
                    && log.contains("errorCode=internal_server_error")
                    && log.contains("method=throwBizErrorWithCause")
                    && log.contains("causeMessage=테스트용 원인 예외")
                    && log.contains("httpMethod=GET")
                    && log.contains("uri=/test/monitor/biz-error-with-cause"));
        }
    }
}
