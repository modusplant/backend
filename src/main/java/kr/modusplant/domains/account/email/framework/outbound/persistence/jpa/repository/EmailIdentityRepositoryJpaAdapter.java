package kr.modusplant.domains.account.email.framework.outbound.persistence.jpa.repository;

import kr.modusplant.domains.account.email.usecase.port.repository.EmailIdentityRepository;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.entity.MemberAuthEntity;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.framework.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.framework.jpa.exception.enums.EntityErrorCode;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Password;
import kr.modusplant.shared.persistence.constant.TableName;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class EmailIdentityRepositoryJpaAdapter implements EmailIdentityRepository {

    private final MemberAuthJpaRepository memberAuthJpaRepository;
    private final PasswordEncoder passwordEncoder;

    public EmailIdentityRepositoryJpaAdapter(MemberAuthJpaRepository memberAuthJpaRepository,
                                             @Qualifier("bcryptPasswordEncoder") PasswordEncoder passwordEncoder) {
        this.memberAuthJpaRepository = memberAuthJpaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public boolean existsByEmailAndProvider(Email email, AuthProvider provider) {
        return memberAuthJpaRepository.existsByEmailAndProvider(email.getValue(), provider);
    }

    @Override
    public void updatePassword(Email email, Password pw) {
        MemberAuthEntity memberAuthEntity = memberAuthJpaRepository.findByEmailAndProvider(email.getValue(), AuthProvider.BASIC)
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_MEMBER_AUTH, TableName.SITE_MEMBER_AUTH));
        memberAuthEntity.updatePassword(passwordEncoder.encode(pw.getValue()));
        memberAuthJpaRepository.save(memberAuthEntity);
    }

    @Override
    public Optional<AuthProvider> findProviderByEmail(Email email) {
        return memberAuthJpaRepository.findByEmail(email.getValue()).map(MemberAuthEntity::getProvider);
    }
}
