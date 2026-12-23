package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import static kr.modusplant.jooq.Tables.*;
import static org.jooq.impl.DSL.any;

@Repository
@RequiredArgsConstructor
public class ActivitySubjectPostJooqRepository {
    private final DSLContext dsl;

    public void deleteRelatedRecordsByPostUlids(String[] postUlids) {
        dsl.batch(
                dsl.deleteFrom(COMM_POST_LIKE)
                        .where(COMM_POST_LIKE.POST_ULID.eq(any(postUlids))),

                dsl.deleteFrom(COMM_POST_BOOKMARK)
                        .where(COMM_POST_BOOKMARK.POST_ULID.eq(any(postUlids))),

                dsl.deleteFrom(COMM_POST_ABU_REP)
                        .where(COMM_POST_ABU_REP.POST_ULID.eq(any(postUlids))),

                dsl.deleteFrom(COMM_POST_ABUSE_REPORT_DASHBOARD)
                        .where(COMM_POST_ABUSE_REPORT_DASHBOARD.POST_ULID.eq(any(postUlids))),

                dsl.deleteFrom(COMM_POST_AUTO_ABU_REP)
                        .where(COMM_POST_AUTO_ABU_REP.POST_ULID.eq(any(postUlids)))
        ).execute();
    }

    public void deleteAllByPostUlids(String[] postUlids) {
        dsl.deleteFrom(COMM_POST)
                .where(COMM_POST.ULID.eq(any(postUlids)))
                .execute();
    }
}
