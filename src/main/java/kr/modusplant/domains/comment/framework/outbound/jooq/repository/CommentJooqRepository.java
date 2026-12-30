package kr.modusplant.domains.comment.framework.outbound.jooq.repository;

import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

import static kr.modusplant.jooq.Tables.COMM_COMMENT;

@Repository
@RequiredArgsConstructor
public class CommentJooqRepository {
    private final DSLContext dsl;

    public void markCommentsAsDeletedSoftlyByPostUlid(String postUlid) {
        dsl.update(COMM_COMMENT)
                .set(COMM_COMMENT.IS_DELETED_SOFTLY, true)
                .set(COMM_COMMENT.UPDATED_AT, LocalDateTime.now())
                .set(COMM_COMMENT.VER, COMM_COMMENT.VER.plus(1))
                .where(COMM_COMMENT.POST_ULID.eq(postUlid)
                        .and(COMM_COMMENT.IS_DELETED_SOFTLY.isFalse()))
                .execute();
    }
}
