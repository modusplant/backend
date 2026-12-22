package kr.modusplant.infrastructure.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.util.SecurityLoggerUtils;
import kr.modusplant.infrastructure.security.util.SecurityResponseUtils;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import kr.modusplant.shared.library.jackson.DataResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import java.io.IOException;

@RequiredArgsConstructor
public class WriteResponseLoginFailureHandler implements AuthenticationFailureHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {

        if(exception instanceof BusinessAuthenticationException ex) {
            SecurityResponseUtils.writeResponse(
                    response, ex.getErrorCode().getHttpStatus(),
                    objectMapper.writeValueAsString(DataResponse
                            .of(ex.getErrorCode()))
            );
        } else {
            SecurityLoggerUtils.logUnknownException(exception);
            SecurityResponseUtils.writeResponse(
                    response,
                    GeneralErrorCode.GENERIC_ERROR.getHttpStatus(),
                    objectMapper.writeValueAsString(
                            DataResponse.of(GeneralErrorCode.GENERIC_ERROR))
            );
        }
    }
}
