package kr.modusplant.domains.comment.domain.enums;

public enum CommentDeletionType {
    SOFT,
    ABUSE_REPORT;

    public static CommentDeletionType from(Boolean isDeletedSoftly, Boolean isDeletedByAbuseReport) {
        if (Boolean.TRUE.equals(isDeletedSoftly)) {
            return SOFT;
        }
        return Boolean.TRUE.equals(isDeletedByAbuseReport) ? ABUSE_REPORT : null;
    }
}
