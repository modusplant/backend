package kr.modusplant.domains.member.usecase.record;

import java.util.UUID;

public record CommentAbuseReportDismissRecord(String postUlid, String path, UUID memberId) {
}
