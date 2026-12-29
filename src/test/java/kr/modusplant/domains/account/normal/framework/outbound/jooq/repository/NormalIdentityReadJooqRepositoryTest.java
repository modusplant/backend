package kr.modusplant.domains.account.normal.framework.outbound.jooq.repository;

import kr.modusplant.jooq.tables.SiteMemberAuth;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.kernel.common.util.EmailTestUtils;
import kr.modusplant.shared.kernel.common.util.NicknameTestUtils;
import org.jooq.DSLContext;
import org.jooq.Record1;
import org.jooq.Result;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.jooq.tools.jdbc.MockConnection;
import org.jooq.tools.jdbc.MockDataProvider;
import org.jooq.tools.jdbc.MockResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_PW;
import static kr.modusplant.domains.account.shared.kernel.common.util.AccountIdTestUtils.testNormalMemberId;
import static org.assertj.core.api.Assertions.assertThat;

public class NormalIdentityReadJooqRepositoryTest implements
        EmailTestUtils, NicknameTestUtils {
    private final SiteMemberAuth memberAuth = SiteMemberAuth.SITE_MEMBER_AUTH;

    private NormalIdentityReadJooqRepository createRepository(MockDataProvider provider) {
        MockConnection connection = new MockConnection(provider);
        DSLContext dsl = DSL.using(connection, SQLDialect.POSTGRES);
        return new NormalIdentityReadJooqRepository(dsl);
    }

    @Test
    @DisplayName("회원의 식별자로 비밀번호 조회 시 Optional 반환")
    void testFindPasswordByMemberId_givenValidMemberId_willReturnOptional() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();

            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Result<Record1<String>> result = dsl.newResult(memberAuth.PW);
            result.add(
                    dsl.newRecord(memberAuth.PW).value1(MEMBER_AUTH_BASIC_USER_PW)
            );

            if (bindings[0].equals(testNormalMemberId.getValue()) && bindings[1].equals(AuthProvider.BASIC.name())) {
                return new MockResult[] {
                        new MockResult(0, result)
                };
            }
            return new MockResult[] { new MockResult(0, null) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when
        Optional<String> result = repository.findPasswordByMemberId(testNormalMemberId.getValue());

        // then
        assertThat(result).contains(MEMBER_AUTH_BASIC_USER_PW);
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 비밀번호 조회 시 빈 Optional 반환")
    void testFindPasswordByMemberId_givenNotFoundMemberId_willReturnEmptyOptional() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.PW)) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when & then
        assertThat(repository.findPasswordByMemberId(testNormalMemberId.getValue())).isEmpty();
    }

    @Test
    @DisplayName("회원의 식별자로 Email 조회 시 Optional 반환")
    void testFindEmailByMemberId_givenValidMemberId_willReturnOptional() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();

            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Result<Record1<String>> result = dsl.newResult(memberAuth.EMAIL);
            result.add(
                    dsl.newRecord(memberAuth.EMAIL).value1(testNormalUserEmail.getValue())
            );

            if (bindings[0].equals(testNormalMemberId.getValue())) {
                return new MockResult[] {
                        new MockResult(0, result)
                };
            }
            return new MockResult[] { new MockResult(0, null) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when
        Optional<String> result = repository.findEmailByMemberId(testNormalMemberId.getValue());

        // then
        assertThat(result).contains(testNormalUserEmail.getValue());
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 Email 조회 시 빈 Optional 반환")
    void testFindEmailByMemberId_givenNotFoundMemberId_willReturnEmptyOptional() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.EMAIL)) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when & then
        assertThat(repository.findEmailByMemberId(testNormalMemberId.getValue())).isEmpty();
    }

    @Test
    @DisplayName("회원의 식별자로 인증 제공자 조회 시 Optional 반환")
    void testFindAuthProviderByMemberId_givenValidMemberId_willReturnOptional() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();

            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Result<Record1<String>> result = dsl.newResult(memberAuth.PROVIDER);
            result.add(
                    dsl.newRecord(memberAuth.PROVIDER).value1(AuthProvider.BASIC.name())
            );

            if (bindings[0].equals(testNormalMemberId.getValue())) {
                return new MockResult[] {
                        new MockResult(0, result)
                };
            }
            return new MockResult[] { new MockResult(0, null) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when
        Optional<String> result = repository.findAuthProviderByMemberId(testNormalMemberId.getValue());

        // then
        assertThat(result).contains(AuthProvider.BASIC.name());
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 인증 제공자 조회 시 빈 Optional 반환")
    void testFindAuthProviderByMemberId_givenNotFoundMemberId_willReturnEmptyOptional() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.PROVIDER)) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when & then
        assertThat(repository.findAuthProviderByMemberId(testNormalMemberId.getValue())).isEmpty();
    }

    @Test
    @DisplayName("존재하지 않는 이메일로 인증 제공자 조회 시 빈 Optional 반환")
    void testFindAuthProviderByEmail_givenNotFoundEmail_willReturnEmptyOptional() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.PROVIDER)) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when & then
        assertThat(repository.findAuthProviderByEmail(testNormalUserEmail.getValue())).isEmpty();
    }

    @Test
    @DisplayName("회원의 식별자로 회원의 존재 유무 확인하기")
    void testExistsByMemberId_givenValidMemberId_willReturnBoolean() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();

            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Result<Record1<Integer>> result = dsl.newResult(DSL.inline(1));
            result.add(dsl.newRecord(DSL.inline(1)).values(1));

            if (bindings[0].equals(testNormalMemberId.getValue())) {
                return new MockResult[] {
                        new MockResult(0, result)
                };
            }
            return new MockResult[] { new MockResult(0, null) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when
        boolean result = repository.existsByMemberId(testNormalMemberId.getValue());

        // then
        assertThat(result).isEqualTo(true);
    }

    @Test
    @DisplayName("회원의 이메일과 인증 제공자로 회원의 존재 유무 확인하기")
    void testExistsByEmail_givenValidEmail_willReturnBoolean() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();

            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Result<Record1<Integer>> result = dsl.newResult(DSL.inline(1));
            result.add(dsl.newRecord(DSL.inline(1)).values(1));

            if (bindings[0].equals(testNormalUserEmail.getValue())) {
                return new MockResult[] {
                        new MockResult(0, result)
                };
            }
            return new MockResult[] { new MockResult(0, null) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when
        boolean result = repository.existsByEmail(testNormalUserEmail.getValue());

        // then
        assertThat(result).isEqualTo(true);
    }

    @Test
    @DisplayName("회원의 닉네임으로 회원의 존재 유무 확인하기")
    void testExistsByNickname_givenValidNickname_willReturnBoolean() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();

            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Result<Record1<Integer>> result = dsl.newResult(DSL.inline(1));
            result.add(dsl.newRecord(DSL.inline(1)).values(1));

            if (bindings[0].equals(testNormalUserNickname.getValue())) {
                return new MockResult[] {
                        new MockResult(0, result)
                };
            }
            return new MockResult[] { new MockResult(0, null) };
        };

        NormalIdentityReadJooqRepository repository = createRepository(provider);

        // when
        boolean result = repository.existsByNickname(testNormalUserNickname.getValue());

        // then
        assertThat(result).isEqualTo(true);
    }
}
