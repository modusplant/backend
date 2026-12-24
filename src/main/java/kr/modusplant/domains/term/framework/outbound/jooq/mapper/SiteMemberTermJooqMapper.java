package kr.modusplant.domains.term.framework.outbound.jooq.mapper;

import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;
import org.jooq.Record;
import org.springframework.stereotype.Component;

import static kr.modusplant.jooq.Tables.SITE_MEMBER;
import static kr.modusplant.jooq.Tables.SITE_MEMBER_TERM;

@Component
public class SiteMemberTermJooqMapper {

    public SiteMemberTermReadModel toSiteMemberTermReadModel(Record record) {
        return new SiteMemberTermReadModel(
                record.get(SITE_MEMBER_TERM.UUID),
                record.get(SITE_MEMBER.IS_WITHDRAWN),
                record.get(SITE_MEMBER_TERM.AGREED_TOU_VER),
                record.get(SITE_MEMBER_TERM.AGREED_PRIV_POLI_VER),
                record.get(SITE_MEMBER_TERM.AGREED_COMM_POLI_VER)
        );
    }
}
