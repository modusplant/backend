package kr.modusplant.domains.account.normal.framework.outbound.jooq.repository;

import kr.modusplant.domains.account.normal.domain.exception.enums.NormalIdentityErrorCode;
import kr.modusplant.domains.account.normal.usecase.port.repository.NormalIdentityReadRepository;
import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.jooq.tables.SiteMember;
import kr.modusplant.jooq.tables.SiteMemberAuth;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.framework.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.persistence.constant.TableName;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NormalIdentityReadRepositoryJooqAdapter implements
        NormalIdentityReadRepository {

    private final SiteMemberAuth memberAuth = SiteMemberAuth.SITE_MEMBER_AUTH;
    private final SiteMember member = SiteMember.SITE_MEMBER;
    private final DSLContext dsl;

    @Override
    public String getMemberPassword(AccountId accountId) {
        return dsl.select(memberAuth.PW)
                .from(memberAuth)
                .where(memberAuth.UUID.eq(accountId.getValue())).and(memberAuth.PROVIDER.eq(AuthProvider.BASIC.name()))
                .fetchOptional(memberAuth.PW)
                .orElseThrow(NormalIdentityReadRepositoryJooqAdapter::createNotFoundAccountException);
    }

    @Override
    public Email getMemberEmail(AccountId accountId) {
        String fetchedEmail = dsl.select(memberAuth.EMAIL)
                .from(memberAuth)
                .where(memberAuth.UUID.eq(accountId.getValue()))
                .fetchOptional(memberAuth.EMAIL)
                .orElseThrow(NormalIdentityReadRepositoryJooqAdapter::createNotFoundAccountException);
        return Email.create(fetchedEmail);
    }

    @Override
    public AuthProvider getAuthProvider(AccountId accountId) {
        String authProvider = dsl.select(memberAuth.PROVIDER)
                .from(memberAuth)
                .where(memberAuth.UUID.eq(accountId.getValue()))
                .fetchOptional(memberAuth.PROVIDER)
                .orElseThrow(NormalIdentityReadRepositoryJooqAdapter::createNotFoundAccountException);
        return AuthProvider.valueOf(authProvider);
    }

    @Override
    public AuthProvider getAuthProvider(Email email) {
        String fetchedAuthProvider = dsl.select(memberAuth.PROVIDER)
                .from(memberAuth)
                .where(memberAuth.EMAIL.eq(email.getValue()))
                .fetchOptional(0, String.class)
                .orElseThrow(NormalIdentityReadRepositoryJooqAdapter::createNotFoundAccountException);
        return AuthProvider.valueOf(fetchedAuthProvider);
    }

    @Override
    public boolean existsByMemberId(AccountId accountId) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(memberAuth)
                        .where(memberAuth.UUID.eq(accountId.getValue()))
        );
    }

    @Override
    public boolean existsByEmail(Email email) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(memberAuth)
                        .where(memberAuth.EMAIL.eq(email.getValue()))
        );
    }

    @Override
    public boolean existsByNickname(Nickname nickname) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(member)
                        .where(member.NICKNAME.eq(nickname.getValue()))
        );
    }

    private static NotFoundEntityException createNotFoundAccountException() {
        return new NotFoundEntityException(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT, TableName.SITE_MEMBER_AUTH);
    }
}
