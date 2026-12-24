package kr.modusplant.domains.term.adapter.mapper;

import kr.modusplant.domains.term.domain.aggregate.SiteMemberTerm;
import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;
import kr.modusplant.domains.term.usecase.port.mapper.SiteMemberTermMapper;
import kr.modusplant.domains.term.usecase.response.SiteMemberTermListItemResponse;
import kr.modusplant.domains.term.usecase.response.SiteMemberTermResponse;
import org.springframework.stereotype.Component;

@Component
public class SiteMemberTermMapperImpl implements SiteMemberTermMapper {
    @Override
    public SiteMemberTermResponse toSiteMemberTermResponse(SiteMemberTerm siteMemberTerm) {
        return new SiteMemberTermResponse(
                siteMemberTerm.getSiteMemberTermId().getValue(),
                siteMemberTerm.getAgreedTermsOfUseVersion(),
                siteMemberTerm.getAgreedPrivacyPolicyVersion(),
                siteMemberTerm.getAgreedCommunityPolicyVersion()
        );
    }

    @Override
    public SiteMemberTermListItemResponse toSiteMemberTermListItemResponse(SiteMemberTermReadModel readModel) {
        return new SiteMemberTermListItemResponse(
                readModel.isWithdrawn() ? null : readModel.uuid(),
                readModel.isWithdrawn(),
                readModel.agreedTermsOfUseVersion(),
                readModel.agreedPrivacyPolicyVersion(),
                readModel.agreedCommunityPolicyVersion()
        );
    }
}
