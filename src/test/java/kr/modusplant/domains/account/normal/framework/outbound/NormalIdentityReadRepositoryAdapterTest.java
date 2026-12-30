package kr.modusplant.domains.account.normal.framework.outbound;

import kr.modusplant.domains.account.identity.common.util.framework.outbound.jpa.entity.MemberAuthEntityTestUtils;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.domains.account.normal.domain.exception.enums.NormalIdentityErrorCode;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.kernel.common.util.EmailTestUtils;
import kr.modusplant.shared.kernel.common.util.NicknameTestUtils;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_PW;
import static kr.modusplant.domains.account.shared.kernel.common.util.AccountIdTestUtils.testNormalMemberId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

class NormalIdentityReadRepositoryAdapterTest implements MemberAuthEntityTestUtils, EmailTestUtils, NicknameTestUtils {
    private final MemberAuthJpaRepository memberAuthJpaRepository = Mockito.mock(MemberAuthJpaRepository.class);
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final NormalIdentityReadRepositoryAdapter normalIdentityReadRepositoryAdapter =
            new NormalIdentityReadRepositoryAdapter(memberAuthJpaRepository, memberJpaRepository);

    @Test
    @DisplayName("회원의 식별자로 비밀번호 조회 시 String 반환")
    void testGetMemberPassword_givenValidMemberId_willReturnString() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue()))
                .willReturn(Optional.of(createMemberAuthBasicUserEntityBuilder().build()));

        // when & then
        assertThat(normalIdentityReadRepositoryAdapter.getMemberPassword(testNormalMemberId)).isEqualTo(MEMBER_AUTH_BASIC_USER_PW);
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 비밀번호 조회 시 예외 반환")
    void testGetMemberPassword_givenNotFoundMemberId_willThrowException() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> normalIdentityReadRepositoryAdapter.getMemberPassword(testNormalMemberId));
        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("소셜 회원의 식별자로 비밀번호 조회 시 예외 반환")
    void testGetMemberPassword_givenSocialMemberId_willThrowException() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue()))
                .willReturn(Optional.of(createMemberAuthBasicGoogleEntityBuilder().build()));

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> normalIdentityReadRepositoryAdapter.getMemberPassword(testNormalMemberId));
        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("회원의 식별자로 이메일 조회 시 Email 반환")
    void testGetMemberEmail_givenValidMemberId_willReturnEmail() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue()))
                .willReturn(Optional.of(createMemberAuthBasicUserEntityBuilder().email(testNormalUserEmail.getValue()).build()));

        // when & then
        assertThat(normalIdentityReadRepositoryAdapter.getMemberEmail(testNormalMemberId)).isEqualTo(testNormalUserEmail);
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 이메일 조회 시 예외 반환")
    void testGetMemberEmail_givenNotFoundMemberId_willThrowException() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> normalIdentityReadRepositoryAdapter.getMemberEmail(testNormalMemberId));
        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("회원의 식별자로 인증 제공자 조회 시 AuthProvider 반환")
    void testGetAuthProvider_givenValidMemberId_willReturnAuthProvider() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue()))
                .willReturn(Optional.of(createMemberAuthBasicUserEntityBuilder().build()));

        // when & then
        assertThat(normalIdentityReadRepositoryAdapter.getAuthProvider(testNormalMemberId)).isEqualTo(AuthProvider.BASIC);
    }

    @Test
    @DisplayName("존재하지 않는 회원의 식별자로 인증 제공자 조회 시 예외 반환")
    void testGetAuthProvider_givenNotFoundMemberId_willThrowException() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> normalIdentityReadRepositoryAdapter.getAuthProvider(testNormalMemberId));
        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("이메일로 AuthProvider 반환")
    void testGetAuthProvider_givenValidEmail_willReturnAuthProvider() {
        // given
        given(memberAuthJpaRepository.findByEmail(testNormalUserEmail.getValue()))
                .willReturn(Optional.of(createMemberAuthBasicUserEntityBuilder().build()));

        // when & then
        assertThat(normalIdentityReadRepositoryAdapter.getAuthProvider(testNormalUserEmail)).isEqualTo(AuthProvider.BASIC);
    }

    @Test
    @DisplayName("존재하지 않는 이메일로 인증 제공자 조회 시 예외 반환")
    void testGetAuthProvider_givenNotFoundEmail_willThrowException() {
        // given
        given(memberAuthJpaRepository.findByEmail(testNormalUserEmail.getValue())).willReturn(Optional.empty());

        // when & then
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> normalIdentityReadRepositoryAdapter.getAuthProvider(testNormalUserEmail));
        assertThat(exception.getErrorCode()).isEqualTo(NormalIdentityErrorCode.NOT_FOUND_ACCOUNT);
    }

    @Test
    @DisplayName("존재하는 회원의 식별자로 true 반환")
    void testExistsByMemberId_givenExistingMemberId_willReturnTrue() {
        // given
        given(memberAuthJpaRepository.existsByUuid(testNormalMemberId.getValue()))
                .willReturn(true);

        // when & then
        assertThat(normalIdentityReadRepositoryAdapter.existsByMemberId(testNormalMemberId)).isTrue();
    }

    @Test
    @DisplayName("존재하는 회원의 이메일로 true 반환")
    void testExistsByEmail_givenExistingEmail_willReturnTrue() {
        // given
        given(memberAuthJpaRepository.existsByEmail(testNormalUserEmail.getValue()))
                .willReturn(true);

        // when & then
        assertThat(normalIdentityReadRepositoryAdapter.existsByEmail(testNormalUserEmail)).isTrue();
    }

    @Test
    @DisplayName("존재하는 회원의 닉네임으로 true 반환")
    void testExistsByNickname_givenExistingNickname_willReturnTrue() {
        // given
        given(memberJpaRepository.existsByNickname(testNormalUserNickname.getValue()))
                .willReturn(true);

        // when & then
        assertThat(normalIdentityReadRepositoryAdapter.existsByNickname(testNormalUserNickname)).isTrue();
    }
}
