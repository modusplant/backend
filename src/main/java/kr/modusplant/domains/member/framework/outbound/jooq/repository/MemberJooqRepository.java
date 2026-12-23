package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.UUID;

import static kr.modusplant.jooq.Tables.*;

@Repository
@RequiredArgsConstructor
public class MemberJooqRepository {
    private final DSLContext dsl;

    public String getProfileImagePathByMemberId(UUID memberId) {
        return dsl.select(SITE_MEMBER_PROF.IMAGE_PATH)
                .from(SITE_MEMBER_PROF)
                .where(SITE_MEMBER_PROF.UUID.eq(memberId))
                .fetchOneInto(String.class);
    }

    public void deletePersonalRecordsByMemberId(UUID memberId) {
        dsl.batch(
                dsl.deleteFrom(REFRESH_TOKEN)
                        .where(REFRESH_TOKEN.MEMB_UUID.eq(memberId)),

                dsl.deleteFrom(FCM_TOKEN)
                        .where(FCM_TOKEN.MEMB_UUID.eq(memberId)),

                dsl.deleteFrom(COMM_NOTIFICATION)
                        .where(COMM_NOTIFICATION.RECIPIENT_ID.eq(memberId)),

                dsl.deleteFrom(COMM_POST_BOOKMARK)
                        .where(COMM_POST_BOOKMARK.MEMB_UUID.eq(memberId)),

                dsl.deleteFrom(SITE_MEMBER_PROF)
                        .where(SITE_MEMBER_PROF.UUID.eq(memberId)),

                dsl.deleteFrom(SITE_MEMBER_AUTH)
                        .where(SITE_MEMBER_AUTH.UUID.eq(memberId))
        ).execute();
    }

    public void clearNotificationActorNicknameByMemberId(UUID memberId) {
        dsl.update(COMM_NOTIFICATION)
                .setNull(COMM_NOTIFICATION.ACTOR_NICKNAME)
                .where(COMM_NOTIFICATION.ACTOR_ID.eq(memberId))
                .execute();
    }
}
