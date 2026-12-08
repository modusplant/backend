package kr.modusplant.domains.account.normal.framework.outbound.jooq.repository;

import kr.modusplant.domains.account.normal.domain.exception.enums.NormalIdentityErrorCode;
import kr.modusplant.jooq.tables.SiteMemberAuth;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.framework.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.kernel.Email;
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

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_PW;
import static kr.modusplant.domains.account.shared.kernel.common.util.AccountIdTestUtils.testNormalMemberId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class NormalIdentityReadRepositoryJooqAdapterTest implements
        EmailTestUtils, NicknameTestUtils {
    private final SiteMemberAuth memberAuth = SiteMemberAuth.SITE_MEMBER_AUTH;

    private NormalIdentityReadRepositoryJooqAdapter createRepository(MockDataProvider provider) {
        MockConnection connection = new MockConnection(provider);
        DSLContext dsl = DSL.using(connection, SQLDialect.POSTGRES);
        return new NormalIdentityReadRepositoryJooqAdapter(dsl);
    }

    @Test
    @DisplayName("사용자의 식별자로 비밀번호 가져오기")
    void testGetMemberPassword_givenValidMemberId_willGetPassword() {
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

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when
        String result = repository.getMemberPassword(testNormalMemberId);

        // then
        assertThat(result).isEqualTo(MEMBER_AUTH_BASIC_USER_PW);
    }

    @Test
    @DisplayName("존재하지 않는 사용자의 식별자로 비밀번호 조회 시 예외 반환")
    void testGetMemberPassword_givenNotFoundMemberId_willThrowException() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.PW)) };
        };

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> repository.getMemberPassword(testNormalMemberId));

        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("사용자의 식별자로 Email 반환")
    void testGetMemberEmail_givenValidMemberId_willReturnEmail() {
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

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when
        Email result = repository.getMemberEmail(testNormalMemberId);

        // then
        assertThat(result).isEqualTo(testNormalUserEmail);
    }

    @Test
    @DisplayName("존재하지 않는 사용자의 식별자로 Email 조회 시 예외 반환")
    void testGetMemberEmail_givenNotFoundMemberId_willThrowException() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.EMAIL)) };
        };

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> repository.getMemberEmail(testNormalMemberId));

        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("사용자의 식별자로 인증 제공자 반환")
    void testGetAuthProvider_givenValidMemberId_willReturnAuthProvider() {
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

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when
        AuthProvider result = repository.getAuthProvider(testNormalMemberId);

        // then
        assertThat(result).isEqualTo(AuthProvider.BASIC);
    }

    @Test
    @DisplayName("존재하지 않는 사용자의 식별자로 인증 제공자 조회 시 예외 반환")
    void testGetAuthProvider_givenNotFoundMemberId_willThrowException() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.PROVIDER)) };
        };

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> repository.getAuthProvider(testNormalMemberId));

        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("존재하지 않는 이메일로 인증 제공자 조회 시 예외 반환")
    void testGetAuthProvider_givenNotFoundEmail_willThrowException() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            return new MockResult[] { new MockResult(0, dsl.newResult(memberAuth.PROVIDER)) };
        };

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> repository.getAuthProvider(testNormalUserEmail));

        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("사용자의 식별자로 사용자의 존재 유무 확인하기")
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

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when
        boolean result = repository.existsByMemberId(testNormalMemberId);

        // then
        assertThat(result).isEqualTo(true);
    }

    @Test
    @DisplayName("사용자의 이메일과 인증 제공자로 사용자의 존재 유무 확인하기")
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

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when
        boolean result = repository.existsByEmail(testNormalUserEmail);

        // then
        assertThat(result).isEqualTo(true);
    }

    @Test
    @DisplayName("사용자의 닉네임으로 사용자의 존재 유무 확인하기")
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

        NormalIdentityReadRepositoryJooqAdapter repository = createRepository(provider);

        // when
        boolean result = repository.existsByNickname(testNormalUserNickname);

        // then
        assertThat(result).isEqualTo(true);
    }
}
