package kr.modusplant.domains.account.normal.framework.outbound;

import kr.modusplant.domains.account.normal.domain.exception.enums.NormalIdentityErrorCode;
import kr.modusplant.domains.account.normal.framework.outbound.jooq.repository.NormalIdentityReadJooqRepository;
import kr.modusplant.domains.account.normal.usecase.port.repository.NormalIdentityReadRepository;
import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NormalIdentityReadRepositoryAdapter implements NormalIdentityReadRepository {
    private final NormalIdentityReadJooqRepository normalIdentityReadJooqRepository;

    @Override
    public String getMemberPassword(AccountId accountId) {
        return normalIdentityReadJooqRepository.findPasswordByMemberId(accountId.getValue())
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public Email getMemberEmail(AccountId accountId) {
        return normalIdentityReadJooqRepository.findEmailByMemberId(accountId.getValue())
                .map(Email::create)
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public AuthProvider getAuthProvider(AccountId accountId) {
        return normalIdentityReadJooqRepository.findAuthProviderByMemberId(accountId.getValue())
                .map(AuthProvider::valueOf)
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public AuthProvider getAuthProvider(Email email) {
        return normalIdentityReadJooqRepository.findAuthProviderByEmail(email.getValue())
                .map(AuthProvider::valueOf)
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public boolean existsByMemberId(AccountId accountId) {
        return normalIdentityReadJooqRepository.existsByMemberId(accountId.getValue());
    }

    @Override
    public boolean existsByEmail(Email email) {
        return normalIdentityReadJooqRepository.existsByEmail(email.getValue());
    }

    @Override
    public boolean existsByNickname(Nickname nickname) {
        return normalIdentityReadJooqRepository.existsByNickname(nickname.getValue());
    }

    private static NotFoundEntityException createNotFoundAccountException() {
        return new NotFoundEntityException(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT, TableName.SITE_MEMBER_AUTH);
    }
}
