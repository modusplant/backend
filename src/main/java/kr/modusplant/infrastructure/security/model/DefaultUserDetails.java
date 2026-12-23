package kr.modusplant.infrastructure.security.model;

import kr.modusplant.infrastructure.security.exception.BannedException;
import kr.modusplant.infrastructure.security.exception.BusinessAuthenticationException;
import kr.modusplant.infrastructure.security.exception.InactiveException;
import kr.modusplant.infrastructure.security.exception.WithdrawnException;
import kr.modusplant.shared.enums.AuthProvider;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Getter
@Builder
public class DefaultUserDetails implements UserDetails {
    private final String email;
    private final String password;
    private final UUID uuid;
    private final String nickname;
    private final AuthProvider provider;
    private final boolean isActive;
    private final boolean isBanned;
    private final boolean isWithdrawn;
    private final List<GrantedAuthority> authorities;

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() { return password; }

    @Override
    public List<GrantedAuthority> getAuthorities() { return authorities; }

    public Optional<BusinessAuthenticationException> getMemberStateException() {
        if (isWithdrawn) {
            return Optional.of(new WithdrawnException());
        }
        if (isBanned) {
            return Optional.of(new BannedException());
        }
        if (!isActive) {
            return Optional.of(new InactiveException());
        }
        return Optional.empty();
    }

    public static DefaultUserDetailsBuilder builder() { return new DefaultUserDetailsBuilder(); }

    public static class DefaultUserDetailsBuilder {
        private String email;
        private String password;
        private UUID uuid;
        private String nickname;
        private AuthProvider provider;
        private boolean isActive;
        private boolean isBanned;
        private boolean isWithdrawn;
        private List<GrantedAuthority> authorities;

        public DefaultUserDetailsBuilder email(String email) {
            this.email = email;
            return this;
        }

        public DefaultUserDetailsBuilder password(String password) {
            this.password = password;
            return this;
        }

        public DefaultUserDetailsBuilder uuid(UUID uuid) {
            this.uuid = uuid;
            return this;
        }

        public DefaultUserDetailsBuilder nickname(String nickname) {
            this.nickname = nickname;
            return this;
        }

        public DefaultUserDetailsBuilder provider(AuthProvider provider) {
            this.provider = provider;
            return this;
        }

        public DefaultUserDetailsBuilder isActive(boolean isActive) {
            this.isActive = isActive;
            return this;
        }

        public DefaultUserDetailsBuilder isBanned(boolean isBanned) {
            this.isBanned = isBanned;
            return this;
        }

        public DefaultUserDetailsBuilder isWithdrawn(boolean isWithdrawn) {
            this.isWithdrawn = isWithdrawn;
            return this;
        }

        public DefaultUserDetailsBuilder authorities(List<GrantedAuthority> authorities) {
            this.authorities = authorities;
            return this;
        }

        public DefaultUserDetails build() {
            return new DefaultUserDetails(this.email, this.password, this.uuid, this.nickname, this.provider, this.isActive, this.isBanned, this.isWithdrawn, this.authorities);
        }
    }
}
