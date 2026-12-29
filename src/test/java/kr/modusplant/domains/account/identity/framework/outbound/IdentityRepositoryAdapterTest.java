package kr.modusplant.domains.account.identity.framework.outbound;

import kr.modusplant.domains.account.identity.common.util.usecase.response.IdentityAuthResponseTestUtils;
import kr.modusplant.domains.account.identity.framework.outbound.jooq.repository.IdentityJooqRepository;
import kr.modusplant.domains.account.shared.exception.enums.AccountErrorCode;
import kr.modusplant.shared.exception.NotFoundValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static kr.modusplant.domains.account.shared.kernel.common.util.AccountIdTestUtils.testNormalMemberId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class IdentityRepositoryAdapterTest implements IdentityAuthResponseTestUtils {
    private final IdentityJooqRepository identityJooqRepository = Mockito.mock(IdentityJooqRepository.class);
    private final IdentityRepositoryAdapter identityRepositoryAdapter =
            new IdentityRepositoryAdapter(identityJooqRepository);

    @Test
    @DisplayName("존재하는 회원의 식별자로 IdentityAuthResponse 반환")
    void testGetAuthInfo_givenExistingMemberId_willReturnIdentityAuthResponse() {
        // given
        given(identityJooqRepository.findAuthInfoByMemberId(testNormalMemberId.getValue()))
                .willReturn(Optional.of(testIdentityAuthResponse));

        // when & then
        assertThat(identityRepositoryAdapter.getAuthInfo(testNormalMemberId)).isEqualTo(testIdentityAuthResponse);
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 예외 반환")
    void testGetAuthInfo_givenNotFoundMemberId_willThrowException() {
        // given
        given(identityJooqRepository.findAuthInfoByMemberId(testNormalMemberId.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundValueException exception = assertThrows(NotFoundValueException.class,
                () -> identityRepositoryAdapter.getAuthInfo(testNormalMemberId));
        assertThat(exception.getErrorCode()).isEqualTo(AccountErrorCode.NOT_FOUND_ACCOUNT);
    }
}
