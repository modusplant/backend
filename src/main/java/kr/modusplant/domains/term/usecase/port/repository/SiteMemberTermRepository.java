package kr.modusplant.domains.term.usecase.port.repository;

import kr.modusplant.domains.term.domain.aggregate.SiteMemberTerm;
import kr.modusplant.domains.term.domain.vo.SiteMemberTermId;
import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;

import java.util.List;
import java.util.Optional;

public interface SiteMemberTermRepository {
    List<SiteMemberTermReadModel> findAll();

    Optional<SiteMemberTerm> findById(SiteMemberTermId siteMemberTermId);

    SiteMemberTerm save(SiteMemberTerm siteMemberTerm);

    void deleteById(SiteMemberTermId siteMemberTermId);

    boolean isIdExist(SiteMemberTermId siteMemberTermId);
}
