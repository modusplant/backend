package kr.modusplant.domains.post.domain.enums;

public enum PostDeletionType {
    SOFT;

    public static PostDeletionType from(Boolean isDeletedSoftly) {
        return Boolean.TRUE.equals(isDeletedSoftly) ? SOFT : null;
    }
}
