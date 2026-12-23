package kr.modusplant.infrastructure.security.provider;

import kr.modusplant.infrastructure.security.exception.AccountStateException;
import kr.modusplant.infrastructure.security.exception.BadCredentialException;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.exception.enums.SecurityErrorCode;
import kr.modusplant.infrastructure.security.model.DefaultAuthToken;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.infrastructure.security.service.DefaultUserDetailsService;
import kr.modusplant.shared.enums.AuthProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

public class DefaultAuthProvider implements AuthenticationProvider {

    private final DefaultUserDetailsService defaultUserDetailsService;
    private final PasswordEncoder passwordEncoder;

    public DefaultAuthProvider(DefaultUserDetailsService defaultUserDetailsService,
                               @Qualifier("bcryptPasswordEncoder") PasswordEncoder passwordEncoder) {
        this.defaultUserDetailsService = defaultUserDetailsService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String email = authentication.getPrincipal().toString();
        String password = authentication.getCredentials().toString();

        DefaultUserDetails userDetails = defaultUserDetailsService.loadUserByUsername(email);

        validateDefaultUserDetails(userDetails, password);
        return new DefaultAuthToken(userDetails, userDetails.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return DefaultAuthToken.class.isAssignableFrom(authentication);
    }

    private void validateDefaultUserDetails(DefaultUserDetails userDetails, String password) {
        if(!passwordEncoder.matches(password, userDetails.getPassword())) {
            throw new BadCredentialException(SecurityErrorCode.BAD_PASSWORD); }

        if (userDetails.getProvider() == AuthProvider.BASIC_GOOGLE) {
            throw new AccountStateException(SecurityErrorCode.FORBIDDEN_GOOGLE_LINKED_ACCOUNT);
        }
        if (userDetails.getProvider() == AuthProvider.BASIC_KAKAO) {
            throw new AccountStateException(SecurityErrorCode.FORBIDDEN_KAKAO_LINKED_ACCOUNT);
        }

        Optional<BusinessAuthenticationException> memberStateException = userDetails.getMemberStateException();
        if (memberStateException.isPresent()) {
            throw memberStateException.get();
        }
    }
}
