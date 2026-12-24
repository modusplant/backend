package kr.modusplant.domains.term.framework.outbound.jooq.repository;

import kr.modusplant.domains.term.framework.outbound.jooq.mapper.SiteMemberTermJooqMapper;
import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.List;

import static kr.modusplant.jooq.Tables.SITE_MEMBER;
import static kr.modusplant.jooq.Tables.SITE_MEMBER_TERM;

@Repository
@RequiredArgsConstructor
public class SiteMemberTermJooqRepository {
    private final DSLContext dsl;
    private final SiteMemberTermJooqMapper siteMemberTermJooqMapper;

    public List<SiteMemberTermReadModel> findAll() {
        return dsl
                .select(
                        SITE_MEMBER_TERM.UUID,
                        SITE_MEMBER.IS_WITHDRAWN,
                        SITE_MEMBER_TERM.AGREED_TOU_VER,
                        SITE_MEMBER_TERM.AGREED_PRIV_POLI_VER,
                        SITE_MEMBER_TERM.AGREED_COMM_POLI_VER
                )
                .from(SITE_MEMBER_TERM)
                .join(SITE_MEMBER).on(SITE_MEMBER_TERM.UUID.eq(SITE_MEMBER.UUID))
                .fetch()
                .map(siteMemberTermJooqMapper::toSiteMemberTermReadModel);
    }
}
