package kr.modusplant.infrastructure.security.model;

import kr.modusplant.infrastructure.security.common.util.SiteMemberUserDetailsTestUtils;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultUserDetailsTest implements SiteMemberUserDetailsTestUtils {

    @ParameterizedTest
    @CsvSource({
            "true, true, false, WITHDRAWN",
            "false, true, false, BANNED",
            "false, false, false, INACTIVE"
    })
    @DisplayName("이용할 수 없는 회원 상태이면 Optional<BusinessAuthenticationException> 반환")
    void testGetMemberStateException_givenUnavailableMemberState_willReturnOptionalOfException(
            boolean isWithdrawn, boolean isBanned, boolean isActive, SecurityErrorCode errorCode) {
        // given
        DefaultUserDetails userDetails = testDefaultMemberUserDetailsBuilder
                .isWithdrawn(isWithdrawn)
                .isBanned(isBanned)
                .isActive(isActive)
                .build();

        // when
        Optional<BusinessAuthenticationException> exception = userDetails.getMemberStateException();

        // then
        assertThat(exception).map(BusinessAuthenticationException::getErrorCode).contains(errorCode);
    }

    @Test
    @DisplayName("이용할 수 있는 회원 상태이면 빈 Optional 반환")
    void testGetMemberStateException_givenAvailableMemberState_willReturnEmptyOptional() {
        // given
        DefaultUserDetails userDetails = testDefaultMemberUserDetailsBuilder
                .isWithdrawn(false)
                .isBanned(false)
                .isActive(true)
                .build();

        // when
        Optional<BusinessAuthenticationException> exception = userDetails.getMemberStateException();

        // then
        assertThat(exception).isEmpty();
    }
}
