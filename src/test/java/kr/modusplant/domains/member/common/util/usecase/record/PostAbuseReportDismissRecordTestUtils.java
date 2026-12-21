package kr.modusplant.domains.member.common.util.usecase.record;

import kr.modusplant.domains.member.usecase.record.PostAbuseReportDismissRecord;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_ADMIN_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;

public interface PostAbuseReportDismissRecordTestUtils {
    PostAbuseReportDismissRecord testPostAbuseReportDismissRecord =
            new PostAbuseReportDismissRecord(TEST_POST_ULID, MEMBER_BASIC_ADMIN_UUID);
}
