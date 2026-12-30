package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.member.usecase.model.read.CommentAbuseReportDashboardReadModel;
import kr.modusplant.domains.post.domain.enums.PostDeletionType;
import kr.modusplant.shared.enums.BooleanWithUnknown;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

import static kr.modusplant.jooq.Tables.*;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static org.jooq.impl.DSL.noCondition;
import static org.jooq.impl.DSL.val;

@Repository
@RequiredArgsConstructor
public class CommentAbuseReportDashboardJooqRepository {
    private final DSLContext dsl;

    public @Nonnull List<CommentAbuseReportDashboardReadModel> getReadModelsByPageSizeAndStatusAndCursor(
            Integer reportPageSize,
            @Nullable String status,
            @Nullable String lastPostUlid,
            @Nullable String lastPath) {

        Condition cursorCondition = (lastPostUlid != null && lastPath != null) ?
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.POST_ULID.lt(lastPostUlid)
                        .or(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.POST_ULID.eq(lastPostUlid)
                                .and(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.PATH.lt(lastPath)))
                : noCondition();
        Condition statusCondition = status != null ?
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.STATUS.eq(status) : noCondition();

        return dsl.select(getDashboardFields())
                .from(COMM_COMMENT_ABUSE_REPORT_DASHBOARD)
                .leftJoin(COMM_POST)
                .on(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.POST_ULID.eq(COMM_POST.ULID))
                .leftJoin(COMM_COMMENT)
                .on(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.POST_ULID.eq(COMM_COMMENT.POST_ULID)
                        .and(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.PATH.eq(COMM_COMMENT.PATH)))
                .leftJoin(SITE_MEMBER)
                .on(COMM_COMMENT.AUTH_MEMB_UUID.eq(SITE_MEMBER.UUID))
                .where(cursorCondition)
                .and(statusCondition)
                .orderBy(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.POST_ULID.desc(),
                        COMM_COMMENT_ABUSE_REPORT_DASHBOARD.PATH.desc())
                .limit(reportPageSize + 1) // 다음 페이지 존재 여부 판단을 위해 1개 더 조회
                .fetch(getDashboardReadModelMapper());
    }

    private Field<?>[] getDashboardFields() {
        return new Field<?>[]{
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.POST_ULID,
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.PATH,
                COMM_COMMENT.CONTENT,
                COMM_POST.IS_DELETED_SOFTLY,
                getIsDeletedFieldFromCommComment(),
                COMM_COMMENT.IS_DELETED_SOFTLY,
                COMM_COMMENT.IS_DELETED_BY_ABUSE_REPORT,
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.REPORT_COUNT,
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.STATUS,
                getStatusValueFieldFromCommCommentAbuseReportDashboard(),
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.FIRST_REPORTED_AT,
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.LAST_REPORTED_AT,
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.IS_AUTO_DETECTED,
                COMM_COMMENT_ABUSE_REPORT_DASHBOARD.AUTO_DETECTED_AT,
                getDisplayTimestampField(),
                SITE_MEMBER.NICKNAME,
                SITE_MEMBER.IS_WITHDRAWN
        };
    }

    private @Nonnull RecordMapper<Record, CommentAbuseReportDashboardReadModel> getDashboardReadModelMapper() {
        return record -> new CommentAbuseReportDashboardReadModel(
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.POST_ULID),
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.PATH),
                record.get(COMM_COMMENT.CONTENT),
                BooleanWithUnknown.fromNullableBoolean(record.get(COMM_POST.IS_DELETED_SOFTLY)).getValue(),
                PostDeletionType.from(record.get(COMM_POST.IS_DELETED_SOFTLY)),
                BooleanWithUnknown.fromNullableBoolean(record.get(getIsDeletedFieldFromCommComment())).getValue(),
                CommentDeletionType.from(
                        record.get(COMM_COMMENT.IS_DELETED_SOFTLY),
                        record.get(COMM_COMMENT.IS_DELETED_BY_ABUSE_REPORT)),
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.REPORT_COUNT),
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.STATUS),
                record.get(getStatusValueFieldFromCommCommentAbuseReportDashboard()),
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.FIRST_REPORTED_AT),
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.LAST_REPORTED_AT),
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.IS_AUTO_DETECTED),
                record.get(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.AUTO_DETECTED_AT),
                record.get(getDisplayTimestampField()),
                Boolean.TRUE.equals(record.get(SITE_MEMBER.IS_WITHDRAWN))
                        ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : record.get(SITE_MEMBER.NICKNAME),
                BooleanWithUnknown.fromNullableBoolean(record.get(SITE_MEMBER.IS_WITHDRAWN)).getValue()
        );
    }

    private @Nonnull Field<Boolean> getIsDeletedFieldFromCommComment() {
        return DSL.field(COMM_COMMENT.IS_DELETED_SOFTLY.isTrue().or(COMM_COMMENT.IS_DELETED_BY_ABUSE_REPORT.isTrue()))
                .as("isDeleted");
    }

    private @Nonnull Field<String> getStatusValueFieldFromCommCommentAbuseReportDashboard() {
        return DSL.case_(COMM_COMMENT_ABUSE_REPORT_DASHBOARD.STATUS)
                .when(AbuseReportStatus.UNCHECKED.name(), val(AbuseReportStatus.UNCHECKED.getValue()))
                .when(AbuseReportStatus.DISMISSED.name(), val(AbuseReportStatus.DISMISSED.getValue()))
                .otherwise(val(AbuseReportStatus.BLINDED.getValue()))
                .as("statusValue");
    }

    private @Nonnull Field<LocalDateTime> getDisplayTimestampField() {
        return COMM_COMMENT_ABUSE_REPORT_DASHBOARD.LAST_REPORTED_AT.as("displayTimestamp");
    }
}
