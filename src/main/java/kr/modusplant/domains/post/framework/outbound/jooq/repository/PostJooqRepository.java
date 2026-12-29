package kr.modusplant.domains.post.framework.outbound.jooq.repository;

import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

import static kr.modusplant.jooq.Tables.COMM_POST;

@Repository
@RequiredArgsConstructor
public class PostJooqRepository {
    private final DSLContext dsl;

    public void markDraftsAsDeletedSoftlyByMemberId(UUID memberId) {
        dsl.update(COMM_POST)
                .set(COMM_POST.IS_DELETED_SOFTLY, true)
                .set(COMM_POST.UPDATED_AT, LocalDateTime.now())
                .set(COMM_POST.VER, COMM_POST.VER.plus(1))
                .where(COMM_POST.AUTH_MEMB_UUID.eq(memberId)
                        .and(COMM_POST.IS_PUBLISHED.isFalse())
                        .and(COMM_POST.IS_DELETED_SOFTLY.isFalse()))
                .execute();
    }
}
