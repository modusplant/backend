package kr.modusplant.domains.account.normal.framework.outbound.jooq.repository;

import kr.modusplant.jooq.tables.SiteMember;
import kr.modusplant.jooq.tables.SiteMemberAuth;
import kr.modusplant.shared.enums.AuthProvider;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class NormalIdentityReadJooqRepository {

    private final SiteMemberAuth memberAuth = SiteMemberAuth.SITE_MEMBER_AUTH;
    private final SiteMember member = SiteMember.SITE_MEMBER;
    private final DSLContext dsl;

    public Optional<String> findPasswordByMemberId(UUID memberId) {
        return dsl.select(memberAuth.PW)
                .from(memberAuth)
                .where(memberAuth.UUID.eq(memberId)).and(memberAuth.PROVIDER.eq(AuthProvider.BASIC.name()))
                .fetchOptional(memberAuth.PW);
    }

    public Optional<String> findEmailByMemberId(UUID memberId) {
        return dsl.select(memberAuth.EMAIL)
                .from(memberAuth)
                .where(memberAuth.UUID.eq(memberId))
                .fetchOptional(memberAuth.EMAIL);
    }

    public Optional<String> findAuthProviderByMemberId(UUID memberId) {
        return dsl.select(memberAuth.PROVIDER)
                .from(memberAuth)
                .where(memberAuth.UUID.eq(memberId))
                .fetchOptional(memberAuth.PROVIDER);
    }

    public Optional<String> findAuthProviderByEmail(String email) {
        return dsl.select(memberAuth.PROVIDER)
                .from(memberAuth)
                .where(memberAuth.EMAIL.eq(email))
                .fetchOptional(0, String.class);
    }

    public boolean existsByMemberId(UUID memberId) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(memberAuth)
                        .where(memberAuth.UUID.eq(memberId))
        );
    }

    public boolean existsByEmail(String email) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(memberAuth)
                        .where(memberAuth.EMAIL.eq(email))
        );
    }

    public boolean existsByNickname(String nickname) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(member)
                        .where(member.NICKNAME.eq(nickname))
        );
    }
}
