package kr.modusplant.domains.account.email.framework.outbound.persistence.jpa.repository;

import kr.modusplant.domains.account.identity.common.util.framework.outbound.jpa.entity.MemberAuthEntityTestUtils;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.entity.MemberAuthEntity;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.framework.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.framework.jpa.exception.enums.EntityErrorCode;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Password;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_EMAIL;
import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.MEMBER_AUTH_BASIC_USER_RAW_PW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

class EmailIdentityRepositoryJpaAdapterTest implements MemberAuthEntityTestUtils {
    private static final String ENCODED_PASSWORD = "encodedPassword";

    private final MemberAuthJpaRepository authJpaRepository = Mockito.mock(MemberAuthJpaRepository.class);
    private final PasswordEncoder passwordEncoder = Mockito.mock(PasswordEncoder.class);
    private final EmailIdentityRepositoryJpaAdapter adapter =
            new EmailIdentityRepositoryJpaAdapter(authJpaRepository, passwordEncoder);

    private final Email email = Email.create(MEMBER_AUTH_BASIC_USER_EMAIL);
    private final Password password = Password.create(MEMBER_AUTH_BASIC_USER_RAW_PW);

    @Test
    @DisplayName("이메일과 인증 제공자가 일치하는 계정이 있으면 true 반환")
    void testExistsByEmailAndProvider_givenExistingAccount_willReturnTrue() {
        // given
        given(authJpaRepository.existsByEmailAndProvider(MEMBER_AUTH_BASIC_USER_EMAIL, AuthProvider.BASIC)).willReturn(true);

        // when
        boolean result = adapter.existsByEmailAndProvider(email, AuthProvider.BASIC);

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("이메일에 해당하는 계정의 인증 제공자를 담은 Optional 반환")
    void testFindProviderByEmail_givenExistingEmail_willReturnOptional() {
        // given
        MemberAuthEntity authEntity = createMemberAuthBasicUserEntityBuilder()
                .member(createMemberBasicUserEntityWithUuid()).build();
        given(authJpaRepository.findByEmail(MEMBER_AUTH_BASIC_USER_EMAIL)).willReturn(Optional.of(authEntity));

        // when
        Optional<AuthProvider> result = adapter.findProviderByEmail(email);

        // then
        assertThat(result).contains(AuthProvider.BASIC);
    }

    @Test
    @DisplayName("이메일에 해당하는 계정이 없으면 빈 Optional 반환")
    void testFindProviderByEmail_givenAbsentEmail_willReturnOptional() {
        // given
        given(authJpaRepository.findByEmail(MEMBER_AUTH_BASIC_USER_EMAIL)).willReturn(Optional.empty());

        // when
        Optional<AuthProvider> result = adapter.findProviderByEmail(email);

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("일반 계정의 비밀번호를 암호화하여 갱신")
    void testUpdatePassword_givenExistingBasicAccount_willUpdatePassword() {
        // given
        MemberAuthEntity authEntity = createMemberAuthBasicUserEntityBuilder()
                .member(createMemberBasicUserEntityWithUuid()).build();
        given(authJpaRepository.findByEmailAndProvider(MEMBER_AUTH_BASIC_USER_EMAIL, AuthProvider.BASIC))
                .willReturn(Optional.of(authEntity));
        given(passwordEncoder.encode(MEMBER_AUTH_BASIC_USER_RAW_PW)).willReturn(ENCODED_PASSWORD);

        // when
        adapter.updatePassword(email, password);

        // then
        assertThat(authEntity.getPw()).isEqualTo(ENCODED_PASSWORD);
        then(authJpaRepository).should().save(authEntity);
    }

    @Test
    @DisplayName("일반 계정이 없으면 예외 반환")
    void testUpdatePassword_givenAbsentBasicAccount_willThrowException() {
        // given
        given(authJpaRepository.findByEmailAndProvider(MEMBER_AUTH_BASIC_USER_EMAIL, AuthProvider.BASIC))
                .willReturn(Optional.empty());

        // when
        NotFoundEntityException exception =
                assertThrows(NotFoundEntityException.class, () -> adapter.updatePassword(email, password));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_MEMBER_AUTH);
        then(authJpaRepository).should(never()).save(any());
    }
}
