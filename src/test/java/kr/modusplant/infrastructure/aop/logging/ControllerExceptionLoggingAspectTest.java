package kr.modusplant.infrastructure.aop.logging;

import jakarta.servlet.http.HttpServletRequest;
import kr.modusplant.infrastructure.aop.logging.fixture.ServiceExceptionTestFixture.BizErrorTestService;
import kr.modusplant.infrastructure.aop.logging.fixture.ServiceExceptionTestFixture.ServiceExceptionTestController;
import kr.modusplant.infrastructure.aop.logging.fixture.ServiceExceptionTestFixture.SysErrorTestService;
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

class ControllerExceptionLoggingAspectTest {
    private final HttpServletRequest request = Mockito.mock(HttpServletRequest.class);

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
    @DisplayName("컨트롤러 예외 발생 시 에러 로그 기록 활동 수행")
    void testControllerLogException_givenControllerThrows_willWriteErrorLog() {
        // given
        ServiceExceptionTestController controller = createAdvisedTarget(
                new ServiceExceptionTestController(new SysErrorTestService(), new BizErrorTestService()),
                new ApiLoggingAspect(), new ControllerExceptionLoggingAspect());
        bindRequest("/test/monitor/sys-error");

        try (LogCaptor logCaptor = LogCaptor.forClass(ControllerExceptionLoggingAspect.class)) {
            // when
            assertThrows(RuntimeException.class, controller::sysError);

            // then
            assertThat(logCaptor.getErrorLogs()).anyMatch(log -> log.contains("[REST ERROR]")
                    && log.contains("method=GET")
                    && log.contains("uri=/test/monitor/sys-error"));
        }
    }
}
