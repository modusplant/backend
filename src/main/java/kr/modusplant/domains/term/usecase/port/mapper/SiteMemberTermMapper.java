package kr.modusplant.domains.term.usecase.port.mapper;

import kr.modusplant.domains.term.domain.aggregate.SiteMemberTerm;
import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;
import kr.modusplant.domains.term.usecase.response.SiteMemberTermListItemResponse;
import kr.modusplant.domains.term.usecase.response.SiteMemberTermResponse;

public interface SiteMemberTermMapper {
    SiteMemberTermResponse toSiteMemberTermResponse(SiteMemberTerm term);
    SiteMemberTermListItemResponse toSiteMemberTermListItemResponse(SiteMemberTermReadModel readModel);
}
