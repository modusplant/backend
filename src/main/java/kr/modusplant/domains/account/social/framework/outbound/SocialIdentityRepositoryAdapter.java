package kr.modusplant.domains.account.social.framework.outbound;

import kr.modusplant.domains.account.identity.framework.outbound.jpa.entity.MemberAuthEntity;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.account.social.domain.exception.SocialAccountConflictException;
import kr.modusplant.domains.account.social.domain.exception.enums.SocialIdentityErrorCode;
import kr.modusplant.domains.account.social.domain.vo.AgreedTerms;
import kr.modusplant.domains.account.social.domain.vo.NewSocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialCredentials;
import kr.modusplant.domains.account.social.framework.outbound.jpa.mapper.supers.SocialIdentityJpaMapper;
import kr.modusplant.domains.account.social.usecase.port.repository.SocialIdentityRepository;
import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberProfileJpaRepository;
import kr.modusplant.domains.term.framework.outbound.jpa.repository.MemberTermJpaRepository;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.enums.AuthProvider;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class SocialIdentityRepositoryAdapter implements SocialIdentityRepository {
    private final MemberJpaRepository memberJpaRepository;
    private final MemberAuthJpaRepository memberAuthJpaRepository;
    private final MemberProfileJpaRepository memberProfileJpaRepository;
    private final MemberTermJpaRepository memberTermJpaRepository;
    private final SocialIdentityJpaMapper socialIdentityJpaMapper;

    public Optional<SocialAccountProfile> getSocialAccountProfileByEmail(Email email) {
        return memberAuthJpaRepository.findByEmail(email.getValue())
                .map(memberAuthEntity -> socialIdentityJpaMapper.toSocialAccountProfile(memberAuthEntity.getMember(),memberAuthEntity));
    }

    @Override
    public SocialAccountProfile getSocialAccountProfileByAccountId(AccountId accountId) {
        MemberAuthEntity memberAuthEntity = memberAuthJpaRepository.findByUuid(accountId.getValue())
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_MEMBER_AUTH, TableName.SITE_MEMBER_AUTH));
        return socialIdentityJpaMapper.toSocialAccountProfile(memberAuthEntity.getMember(),memberAuthEntity);
    }

    @Override
    public SocialAccountProfile updateLoggedInAtAndGetProfile(AccountId accountId) {
        MemberEntity memberEntity = memberJpaRepository.findByUuid(accountId.getValue())
                .orElseThrow();
        memberEntity.updateLoggedInAt(LocalDateTime.now());
        memberEntity = memberJpaRepository.save(memberEntity);
        MemberAuthEntity memberAuthEntity = memberAuthJpaRepository.findByMember(memberEntity)
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_MEMBER_AUTH, TableName.SITE_MEMBER_AUTH));
        return socialIdentityJpaMapper.toSocialAccountProfile(memberEntity, memberAuthEntity);
    }

    @Override
    public SocialAccountProfile saveSocialAccount(NewSocialAccountProfile profile, String introduction, AgreedTerms agreedTerms) {
        MemberEntity memberEntity = memberJpaRepository.save(socialIdentityJpaMapper.toMemberEntity(profile.getNickname(), profile.getRole()));
        MemberAuthEntity memberAuthEntity = memberAuthJpaRepository.save(socialIdentityJpaMapper.toMemberAuthEntity(memberEntity, profile.getSocialCredentials(), profile.getEmail()));
        memberProfileJpaRepository.save(socialIdentityJpaMapper.toMemberProfileEntity(memberEntity,introduction));
        memberTermJpaRepository.save(socialIdentityJpaMapper.toMemberTermEntity(memberEntity,agreedTerms));
        return socialIdentityJpaMapper.toSocialAccountProfile(memberEntity, memberAuthEntity);
    }

    @Override
    public SocialAccountProfile updateSocialLinkedAccount(AccountId accountId, SocialCredentials socialCredentials) {
        MemberAuthEntity memberAuthEntity = memberAuthJpaRepository.findByUuid(accountId.getValue())
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_MEMBER_AUTH, TableName.SITE_MEMBER_AUTH));
        if (memberAuthEntity.getProvider().equals(socialCredentials.getProvider())) {
            throw new SocialAccountConflictException(SocialIdentityErrorCode.ALREADY_LINKED);
        }
        memberAuthEntity.updateAuthProvider(socialCredentials.getProvider());
        memberAuthEntity.updateProviderId(socialCredentials.getProviderId());
        memberAuthEntity = memberAuthJpaRepository.save(memberAuthEntity);
        MemberEntity memberEntity = memberJpaRepository.findByUuid(memberAuthEntity.getUuid())
                .orElseThrow(() -> new NotFoundEntityException(MemberErrorCode.NOT_FOUND_MEMBER, TableName.SITE_MEMBER));
        memberEntity.updateLoggedInAt(LocalDateTime.now());
        memberEntity = memberJpaRepository.save(memberEntity);
        return socialIdentityJpaMapper.toSocialAccountProfile(memberEntity, memberAuthEntity);
    }

    @Override
    public void updateSocialUnlinkedAccount(AccountId accountId) {
        MemberAuthEntity memberAuthEntity = memberAuthJpaRepository.findByUuid(accountId.getValue())
                .orElseThrow(() -> new NotFoundEntityException(EntityErrorCode.NOT_FOUND_MEMBER_AUTH, TableName.SITE_MEMBER_AUTH));
        memberAuthEntity.updateAuthProvider(AuthProvider.BASIC);
        memberAuthEntity.updateProviderId(null);
        memberAuthJpaRepository.save(memberAuthEntity);
    }

    @Override
    public boolean existsByNickname(Nickname nickname) {
        return memberJpaRepository.existsByNickname(nickname.getValue());
    }
}
