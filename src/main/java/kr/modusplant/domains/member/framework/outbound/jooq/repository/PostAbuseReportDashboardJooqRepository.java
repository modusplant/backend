package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.member.usecase.model.read.PostAbuseReportDashboardReadModel;
import kr.modusplant.domains.post.domain.enums.PostDeletionType;
import kr.modusplant.shared.enums.BooleanWithUnknown;
import kr.modusplant.shared.library.jooq.converter.JsonbJsonNodeConverter;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.jooq.impl.DSL;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

import static kr.modusplant.jooq.Tables.*;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static org.jooq.impl.DSL.noCondition;
import static org.jooq.impl.DSL.val;

@Repository
@RequiredArgsConstructor
public class PostAbuseReportDashboardJooqRepository {
    private final DSLContext dsl;
    private final JsonbJsonNodeConverter jsonConverter = new JsonbJsonNodeConverter();

    public @Nonnull List<PostAbuseReportDashboardReadModel> getReadModelsByPageSizeAndStatusAndPostUlid(
            Integer reportPageSize,
            @Nullable String status,
            @Nullable String lastPostUlid) {

        Condition ulidCondition = lastPostUlid != null ?
                COMM_POST_ABUSE_REPORT_DASHBOARD.POST_ULID.lt(lastPostUlid) : noCondition();
        Condition statusCondition = status != null ?
                COMM_POST_ABUSE_REPORT_DASHBOARD.STATUS.eq(status) : noCondition();

        return dsl.select(getDashboardFields())
                .from(COMM_POST_ABUSE_REPORT_DASHBOARD)
                .leftJoin(COMM_POST)
                .on(COMM_POST_ABUSE_REPORT_DASHBOARD.POST_ULID.eq(COMM_POST.ULID))
                .leftJoin(SITE_MEMBER)
                .on(COMM_POST.AUTH_MEMB_UUID.eq(SITE_MEMBER.UUID))
                .where(ulidCondition)
                .and(statusCondition)
                .orderBy(COMM_POST_ABUSE_REPORT_DASHBOARD.POST_ULID.desc())
                .limit(reportPageSize + 1) // 다음 페이지 존재 여부 판단을 위해 1개 더 조회
                .fetch(getDashboardReadModelMapper());
    }

    private Field<?>[] getDashboardFields() {
        return new Field<?>[]{
                COMM_POST_ABUSE_REPORT_DASHBOARD.POST_ULID,
                COMM_POST.TITLE,
                getConvertedContentFieldFromCommPost(),
                COMM_POST.IS_PUBLISHED,
                COMM_POST.IS_DELETED_SOFTLY,
                COMM_POST_ABUSE_REPORT_DASHBOARD.REPORT_COUNT,
                COMM_POST_ABUSE_REPORT_DASHBOARD.STATUS,
                getStatusValueFieldFromCommPostAbuseReportDashboard(),
                COMM_POST_ABUSE_REPORT_DASHBOARD.FIRST_REPORTED_AT,
                COMM_POST_ABUSE_REPORT_DASHBOARD.LAST_REPORTED_AT,
                COMM_POST_ABUSE_REPORT_DASHBOARD.IS_AUTO_DETECTED,
                COMM_POST_ABUSE_REPORT_DASHBOARD.AUTO_DETECTED_AT,
                getDisplayTimestampFieldFromCommPostAbuseReportDashboard(),
                SITE_MEMBER.NICKNAME,
                SITE_MEMBER.IS_WITHDRAWN
        };
    }

    private @Nonnull RecordMapper<Record, PostAbuseReportDashboardReadModel> getDashboardReadModelMapper() {
        return record -> new PostAbuseReportDashboardReadModel(
                record.get(COMM_POST_ABUSE_REPORT_DASHBOARD.POST_ULID),
                record.get(COMM_POST.TITLE),
                record.get(getConvertedContentFieldFromCommPost()),
                record.get(COMM_POST.IS_PUBLISHED),
                BooleanWithUnknown.fromNullableBoolean(record.get(COMM_POST.IS_DELETED_SOFTLY)).getValue(),
                PostDeletionType.from(record.get(COMM_POST.IS_DELETED_SOFTLY)),
                record.get(COMM_POST_ABUSE_REPORT_DASHBOARD.REPORT_COUNT),
                record.get(COMM_POST_ABUSE_REPORT_DASHBOARD.STATUS),
                record.get(getStatusValueFieldFromCommPostAbuseReportDashboard()),
                record.get(COMM_POST_ABUSE_REPORT_DASHBOARD.FIRST_REPORTED_AT),
                record.get(COMM_POST_ABUSE_REPORT_DASHBOARD.LAST_REPORTED_AT),
                record.get(COMM_POST_ABUSE_REPORT_DASHBOARD.IS_AUTO_DETECTED),
                record.get(COMM_POST_ABUSE_REPORT_DASHBOARD.AUTO_DETECTED_AT),
                record.get(getDisplayTimestampFieldFromCommPostAbuseReportDashboard()),
                Boolean.TRUE.equals(record.get(SITE_MEMBER.IS_WITHDRAWN))
                        ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : record.get(SITE_MEMBER.NICKNAME),
                BooleanWithUnknown.fromNullableBoolean(record.get(SITE_MEMBER.IS_WITHDRAWN)).getValue()
        );
    }

    private @NonNull Field<JsonNode> getConvertedContentFieldFromCommPost() {
        return COMM_POST.CONTENT.convert(jsonConverter);
    }

    private @Nonnull Field<LocalDateTime> getDisplayTimestampFieldFromCommPostAbuseReportDashboard() {
        return COMM_POST_ABUSE_REPORT_DASHBOARD.LAST_REPORTED_AT.as("displayTimestamp");
    }

    private @Nonnull Field<String> getStatusValueFieldFromCommPostAbuseReportDashboard() {
        return DSL.case_(COMM_POST_ABUSE_REPORT_DASHBOARD.STATUS)
                .when(AbuseReportStatus.UNCHECKED.name(), val(AbuseReportStatus.UNCHECKED.getValue()))
                .when(AbuseReportStatus.DISMISSED.name(), val(AbuseReportStatus.DISMISSED.getValue()))
                .otherwise(val(AbuseReportStatus.BLINDED.getValue()))
                .as("statusValue");
        }
}
