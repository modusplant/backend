package kr.modusplant.domains.term.framework.outbound;

import kr.modusplant.domains.term.domain.aggregate.SiteMemberTerm;
import kr.modusplant.domains.term.domain.vo.SiteMemberTermId;
import kr.modusplant.domains.term.framework.outbound.jooq.repository.SiteMemberTermJooqRepository;
import kr.modusplant.domains.term.framework.outbound.jpa.entity.MemberTermEntity;
import kr.modusplant.domains.term.framework.outbound.jpa.mapper.MemberTermJpaMapperImpl;
import kr.modusplant.domains.term.framework.outbound.jpa.repository.MemberTermJpaRepository;
import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;
import kr.modusplant.domains.term.usecase.port.repository.SiteMemberTermRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class SiteMemberTermRepositoryAdapter implements SiteMemberTermRepository {
    private final MemberTermJpaMapperImpl siteMemberTermJpaMapper;
    private final MemberTermJpaRepository memberTermJpaRepository;

    private final SiteMemberTermJooqRepository siteMemberTermJooqRepository;

    @Override
    public List<SiteMemberTermReadModel> findAll() {
        return siteMemberTermJooqRepository.findAll();
    }

    @Override
    public Optional<SiteMemberTerm> findById(SiteMemberTermId siteMemberTermId) {
        return memberTermJpaRepository.findById(siteMemberTermId.getValue()).map(siteMemberTermJpaMapper::toSiteMemberTerm);
    }

    @Override
    public SiteMemberTerm save(SiteMemberTerm siteMemberTerm) {
        boolean exists = memberTermJpaRepository.existsById(siteMemberTerm.getSiteMemberTermId().getValue());
        if (exists) {
            MemberTermEntity entity = memberTermJpaRepository.getReferenceById(siteMemberTerm.getSiteMemberTermId().getValue());
            entity.updateAgreedTermsOfUseVersion(siteMemberTerm.getAgreedTermsOfUseVersion());
            entity.updateAgreedPrivacyPolicyVersion(siteMemberTerm.getAgreedPrivacyPolicyVersion());
            entity.updateAgreedCommunityPolicyVersion(siteMemberTerm.getAgreedCommunityPolicyVersion());
            return siteMemberTermJpaMapper.toSiteMemberTerm(entity);
        } else {
            return siteMemberTermJpaMapper.toSiteMemberTerm(memberTermJpaRepository.save(siteMemberTermJpaMapper.toMemberTermNewEntity(siteMemberTerm)));
        }
    }

    @Override
    public void deleteById(SiteMemberTermId siteMemberTermId) {
        memberTermJpaRepository.deleteById(siteMemberTermId.getValue());
    }

    @Override
    public boolean isIdExist(SiteMemberTermId siteMemberTermId) {
        return memberTermJpaRepository.existsById(siteMemberTermId.getValue());
    }
}
