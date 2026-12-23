package kr.modusplant.infrastructure.security.service;

import jakarta.transaction.Transactional;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.entity.MemberAuthEntity;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.infrastructure.security.exception.AccountStateException;
import kr.modusplant.infrastructure.security.model.DefaultUserDetails;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class DefaultUserDetailsService implements UserDetailsService {

    private final MemberJpaRepository memberRepository;
    private final MemberAuthJpaRepository memberAuthRepository;

    @Override
    public DefaultUserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        MemberAuthEntity auth = memberAuthRepository
                .findByEmail(email).orElseThrow(
                        () -> new AccountStateException(EntityErrorCode.NOT_FOUND_MEMBER_AUTH));
        MemberEntity member = memberRepository
                .findByUuid(auth.getMember().getUuid()).orElseThrow(
                        () -> new AccountStateException(MemberErrorCode.NOT_FOUND_MEMBER));

        return DefaultUserDetails.builder()
                .email(auth.getEmail())
                .password(auth.getPw())
                .uuid(auth.getMember().getUuid())
                .nickname(member.getNickname())
                .provider(auth.getProvider())
                .isActive(member.getIsActive())
                .isBanned(member.getIsBanned())
                .isWithdrawn(member.getIsWithdrawn())
                .authorities(List.of(new SimpleGrantedAuthority(member.getRole().name())))
                .build();
    }

    public DefaultUserDetails loadUserByUuid(UUID uuid) {
        MemberEntity member = memberRepository
                .findByUuid(uuid).orElseThrow(
                        () -> new AccountStateException(MemberErrorCode.NOT_FOUND_MEMBER));

        return DefaultUserDetails.builder()
                .uuid(member.getUuid())
                .nickname(member.getNickname())
                .isActive(member.getIsActive())
                .isBanned(member.getIsBanned())
                .isWithdrawn(member.getIsWithdrawn())
                .authorities(List.of(new SimpleGrantedAuthority(member.getRole().name())))
                .build();
    }
}