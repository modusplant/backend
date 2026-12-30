package kr.modusplant.domains.account.normal.framework.outbound;

import kr.modusplant.domains.account.identity.framework.outbound.jpa.entity.MemberAuthEntity;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.domains.account.normal.domain.exception.enums.NormalIdentityErrorCode;
import kr.modusplant.domains.account.normal.usecase.port.repository.NormalIdentityReadRepository;
import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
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
    private final MemberAuthJpaRepository memberAuthJpaRepository;
    private final MemberJpaRepository memberJpaRepository;

    @Override
    public String getMemberPassword(AccountId accountId) {
        return memberAuthJpaRepository.findByUuid(accountId.getValue())
                .filter(memberAuthEntity -> memberAuthEntity.getProvider() == AuthProvider.BASIC)
                .map(MemberAuthEntity::getPw)
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public Email getMemberEmail(AccountId accountId) {
        return memberAuthJpaRepository.findByUuid(accountId.getValue())
                .map(MemberAuthEntity::getEmail)
                .map(Email::create)
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public AuthProvider getAuthProvider(AccountId accountId) {
        return memberAuthJpaRepository.findByUuid(accountId.getValue())
                .map(MemberAuthEntity::getProvider)
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public AuthProvider getAuthProvider(Email email) {
        return memberAuthJpaRepository.findByEmail(email.getValue())
                .map(MemberAuthEntity::getProvider)
                .orElseThrow(NormalIdentityReadRepositoryAdapter::createNotFoundAccountException);
    }

    @Override
    public boolean existsByMemberId(AccountId accountId) {
        return memberAuthJpaRepository.existsByUuid(accountId.getValue());
    }

    @Override
    public boolean existsByEmail(Email email) {
        return memberAuthJpaRepository.existsByEmail(email.getValue());
    }

    @Override
    public boolean existsByNickname(Nickname nickname) {
        return memberJpaRepository.existsByNickname(nickname.getValue());
    }

    private static NotFoundEntityException createNotFoundAccountException() {
        return new NotFoundEntityException(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT, TableName.SITE_MEMBER_AUTH);
    }
}
