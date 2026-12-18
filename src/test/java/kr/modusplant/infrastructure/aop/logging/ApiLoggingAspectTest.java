package kr.modusplant.infrastructure.aop.logging;

import nl.altindag.log.LogCaptor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static kr.modusplant.shared.constant.Regex.PATTERN_TRACE_ID_LOG_FIELD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class ApiLoggingAspectTest {
    private final MockMvc mockMvc;

    @Autowired
    ApiLoggingAspectTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    @DisplayName("REST 컨트롤러 호출 시 API 로그 기록 활동 수행")
    void testTraceApiCall_givenRestControllerCall_willWriteApiLog() throws Exception {
        // given
        LogCaptor logCaptor = LogCaptor.forClass(ApiLoggingAspect.class);
        logCaptor.setLogLevelToInfo();

        // when
        mockMvc.perform(get("/api/admin/v1/monitor/monitor-success")
                        .with(user("admin").authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isOk());

        // then
        boolean logFound = logCaptor.getInfoLogs().stream()
                        .anyMatch(log -> log.contains("method=GET") && log.contains("uri=/api/admin/v1/monitor/monitor-success"));
        assertThat(logFound).isTrue();
    }

    @Test
    @DisplayName("REST 컨트롤러 호출 시 OTel traceId 포함 API 로그 기록 활동 수행")
    void testTraceApiCall_givenRestControllerCall_willWriteOtelTraceIdInApiLog() throws Exception {
        // given
        LogCaptor logCaptor = LogCaptor.forClass(ApiLoggingAspect.class);
        logCaptor.setLogLevelToInfo();

        // when
        mockMvc.perform(get("/api/admin/v1/monitor/monitor-success")
                        .with(user("admin").authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isOk());

        // then
        String restApiLog = logCaptor.getInfoLogs().stream()
                .filter(log -> log.contains("[REST API]"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("[REST API] 로그가 캡처되지 않았습니다"));

        assertThat(PATTERN_TRACE_ID_LOG_FIELD.matcher(restApiLog).find())
                .as("[REST API] 로그에 OTel 트레이스 ID 형식의 traceId 필드가 있어야 함: <%s>", restApiLog)
                .isTrue();
    }
}
