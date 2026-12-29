package kr.modusplant.domains.account.identity.framework.outbound;

import kr.modusplant.domains.account.identity.framework.outbound.jooq.repository.IdentityJooqRepository;
import kr.modusplant.domains.account.identity.usecase.port.repository.IdentityRepository;
import kr.modusplant.domains.account.identity.usecase.response.IdentityAuthResponse;
import kr.modusplant.domains.account.shared.exception.enums.AccountErrorCode;
import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.shared.exception.NotFoundValueException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class IdentityRepositoryAdapter implements IdentityRepository {
    private final IdentityJooqRepository identityJooqRepository;

    @Override
    public IdentityAuthResponse getAuthInfo(AccountId id) {
        return identityJooqRepository.findAuthInfoByMemberId(id.getValue())
                .orElseThrow(() -> new NotFoundValueException(AccountErrorCode.NOT_FOUND_ACCOUNT, "authInfo"));
    }
}
