package kr.modusplant.infrastructure.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.modusplant.infrastructure.security.exception.BannedException;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.ProviderNotFoundException;
import org.springframework.security.core.AuthenticationException;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

class WriteResponseLoginFailureHandlerTest {

    private final ObjectMapper objectMapper = Mockito.mock(ObjectMapper.class);
    private final WriteResponseLoginFailureHandler handler = new WriteResponseLoginFailureHandler(objectMapper);

    @Test
    @DisplayName("BusinessAuthenticationException 발생 시 해당 에러 코드로 응답 작성 활동 수행")
    void testOnAuthenticationFailure_givenBusinessAuthenticationException_willWriteBusinessErrorResponse() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        StringWriter stringWriter = new StringWriter();
        given(response.getWriter()).willReturn(new PrintWriter(stringWriter));
        given(objectMapper.writeValueAsString(any())).willReturn("{\"code\":\"banned\"}");

        // when
        handler.onAuthenticationFailure(request, response, new BannedException());

        // then
        Mockito.verify(response).setStatus(SecurityErrorCode.BANNED.getHttpStatus());
    }

    @Test
    @DisplayName("알 수 없는 인증 예외 발생 시 일반 오류 응답 작성 활동 수행")
    void testOnAuthenticationFailure_givenUnknownAuthenticationException_willWriteGenericErrorResponse() throws Exception {
        // given
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        StringWriter stringWriter = new StringWriter();
        given(response.getWriter()).willReturn(new PrintWriter(stringWriter));
        AuthenticationException exception = new ProviderNotFoundException("no provider");
        given(objectMapper.writeValueAsString(any())).willReturn("{\"code\":\"internal_server_error\"}");

        // when
        handler.onAuthenticationFailure(request, response, exception);

        // then
        Mockito.verify(response).setStatus(GeneralErrorCode.GENERIC_ERROR.getHttpStatus());
    }
}
