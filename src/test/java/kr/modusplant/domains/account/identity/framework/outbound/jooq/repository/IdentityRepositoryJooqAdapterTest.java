package kr.modusplant.domains.account.identity.framework.outbound.jooq.repository;

import kr.modusplant.domains.account.identity.usecase.response.IdentityAuthResponse;
import kr.modusplant.domains.account.shared.exception.enums.AccountErrorCode;
import kr.modusplant.jooq.tables.SiteMember;
import kr.modusplant.jooq.tables.SiteMemberAuth;
import kr.modusplant.shared.exception.NotFoundValueException;
import org.jooq.DSLContext;
import org.jooq.Record3;
import org.jooq.Result;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.jooq.tools.jdbc.MockConnection;
import org.jooq.tools.jdbc.MockDataProvider;
import org.jooq.tools.jdbc.MockResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_EMAIL;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_PROVIDER;
import static kr.modusplant.domains.account.shared.kernel.common.util.AccountIdTestUtils.testNormalMemberId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdentityRepositoryJooqAdapterTest {
    private final SiteMemberAuth memberAuth = SiteMemberAuth.SITE_MEMBER_AUTH;
    private final SiteMember member = SiteMember.SITE_MEMBER;
    private final DSLContext resultDsl = DSL.using(SQLDialect.POSTGRES);

    private IdentityRepositoryJooqAdapter createRepository(MockDataProvider provider) {
        return new IdentityRepositoryJooqAdapter(DSL.using(new MockConnection(provider), SQLDialect.POSTGRES));
    }

    @Test
    @DisplayName("존재하는 회원의 식별자로 IdentityAuthResponse 반환")
    void testGetAuthInfo_givenExistingMemberId_willReturnIdentityAuthResponse() {
        // given
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 2, 3, 4);
        IdentityRepositoryJooqAdapter repository = createRepository(ctx -> {
            assertThat(ctx.bindings()).containsExactly(testNormalMemberId.getValue());
            Result<Record3<String, String, LocalDateTime>> result =
                    resultDsl.newResult(memberAuth.EMAIL, memberAuth.PROVIDER, member.CREATED_AT);
            result.add(resultDsl.newRecord(memberAuth.EMAIL, memberAuth.PROVIDER, member.CREATED_AT)
                    .values(MEMBER_AUTH_BASIC_USER_EMAIL, MEMBER_AUTH_BASIC_USER_PROVIDER.name(), createdAt));
            return new MockResult[]{new MockResult(1, result)};
        });

        // when
        IdentityAuthResponse result = repository.getAuthInfo(testNormalMemberId);

        // then
        assertThat(result).isEqualTo(new IdentityAuthResponse(
                MEMBER_AUTH_BASIC_USER_EMAIL, MEMBER_AUTH_BASIC_USER_PROVIDER, createdAt.toLocalDate()));
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 예외 반환")
    void testGetAuthInfo_givenNotFoundMemberId_willThrowException() {
        // given
        IdentityRepositoryJooqAdapter repository = createRepository(ctx -> new MockResult[]{
                new MockResult(0, resultDsl.newResult(memberAuth.EMAIL, memberAuth.PROVIDER, member.CREATED_AT))});

        // when & then
        NotFoundValueException exception = assertThrows(NotFoundValueException.class,
                () -> repository.getAuthInfo(testNormalMemberId));

        assertThat(exception.getErrorCode()).isEqualTo(AccountErrorCode.NOT_FOUND_ACCOUNT);
    }
}
