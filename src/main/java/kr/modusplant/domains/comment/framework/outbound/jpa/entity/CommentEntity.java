package kr.modusplant.domains.comment.framework.outbound.jpa.entity;

import jakarta.persistence.*;
import kr.modusplant.domains.comment.framework.outbound.jpa.compositekey.CommentCompositeKey;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static kr.modusplant.shared.constant.TableColumnName.*;
import static kr.modusplant.shared.constant.TableName.COMM_COMMENT;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = COMM_COMMENT)
@IdClass(CommentCompositeKey.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@ToString
public class CommentEntity {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE}, optional = false)
    @JoinColumn(name = POST_ULID, foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT))
    @ToString.Exclude
    private PostEntity post;

    @Id
    @Column(name = PATH, nullable = false, updatable = false)
    private String path;

    @ManyToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE}, optional = false)
    @JoinColumn(name = AUTH_MEMB_UUID, foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT))
    @ToString.Exclude
    private MemberEntity authMember;

    @Column(name = "reply_to_path")
    private String replyToPath;

    @Column(name = "like_count", nullable = false)
    private Integer likeCount;

    @Column(name = "content", nullable = false, length = 300)
    @ToString.Exclude
    private String content;

    @Column(name = "is_deleted_softly", nullable = false)
    private Boolean isDeletedSoftly;

    @Column(name = "is_deleted_by_abuse_report", nullable = false)
    private Boolean isDeletedByAbuseReport;

    @Column(name = "is_chosen", nullable = false)
    private Boolean isChosen;

    @Column(name = CREATED_AT, nullable = false)
    @CreatedDate
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    @LastModifiedDate
    private LocalDateTime updatedAt;

    @Column(name = "edited_at")
    private LocalDateTime editedAt;

    @Version
    @Column(nullable = false)
    @ToString.Exclude
    private Long ver;

    public boolean isDeleted() {
        return this.isDeletedSoftly || this.isDeletedByAbuseReport;
    }

    public void increaseLikeCount() {
        this.likeCount++;
    }

    public void decreaseLikeCount() {
        this.likeCount = Math.max(0, this.likeCount - 1);
    }

    public void markAsDeletedSoftly() {
        this.isDeletedSoftly = true;
    }

    public void markAsDeletedByAbuseReport() {
        this.isDeletedByAbuseReport = true;
    }

    public void markAsNotDeletedByAbuseReport() {
        this.isDeletedByAbuseReport = false;
    }

    public void markAsChosen() {
        this.isChosen = true;
    }

    public void markAsNotChosen() {
        this.isChosen = false;
    }

    public void updateContent(String content) { this.content = content; }

    public void updateEditedAt() { this.editedAt = LocalDateTime.now(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CommentEntity that)) return false;

        return new EqualsBuilder()
                .append(getPost(), that.getPost())
                .append(getPath(), that.getPath())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getPost())
                .append(getPath())
                .toHashCode();
    }

    @PrePersist
    public void prePersist() {
        if (this.likeCount == null) {
            this.likeCount = 0;
        }
        if (this.isDeletedSoftly == null) {
            this.isDeletedSoftly = false;
        }
        if (this.isDeletedByAbuseReport == null) {
            this.isDeletedByAbuseReport = false;
        }
        if (this.isChosen == null) {
            this.isChosen = false;
        }
    }

    private CommentEntity(
            PostEntity post, String path, String replyToPath,
            MemberEntity authMember, Integer likeCount,
            String content, Boolean isDeletedSoftly, Boolean isDeletedByAbuseReport, Boolean isChosen
    ) {
        this.post = post;
        this.path = path;
        this.replyToPath = replyToPath;
        this.authMember = authMember;
        this.likeCount = likeCount;
        this.content = content;
        this.isDeletedSoftly = isDeletedSoftly;
        this.isDeletedByAbuseReport = isDeletedByAbuseReport;
        this.isChosen = isChosen;
    }

    public static CommentEntityBuilder builder() {
        return new CommentEntityBuilder();
    }

    public static final class CommentEntityBuilder {
        private PostEntity post;
        private String path;
        private String replyToPath;
        private MemberEntity authMember;
        private Integer likeCount;
        private String content;
        private Boolean isDeletedSoftly;
        private Boolean isDeletedByAbuseReport;
        private Boolean isChosen;

        public CommentEntityBuilder post(final PostEntity post) {
            this.post = post;
            return this;
        }

        public CommentEntityBuilder path(final String path) {
            this.path = path;
            return this;
        }

        public CommentEntityBuilder replyToPath(final String replyToPath) {
            this.replyToPath = replyToPath;
            return this;
        }

        public CommentEntityBuilder authMember(final MemberEntity authMember) {
            this.authMember = authMember;
            return this;
        }

        public CommentEntityBuilder likeCount(final Integer likeCount) {
            this.likeCount = likeCount;
            return this;
        }

        public CommentEntityBuilder content(final String content) {
            this.content = content;
            return this;
        }

        public CommentEntityBuilder isDeletedSoftly(final Boolean isDeletedSoftly) {
            this.isDeletedSoftly = isDeletedSoftly;
            return this;
        }

        public CommentEntityBuilder isDeletedByAbuseReport(final Boolean isDeletedByAbuseReport) {
            this.isDeletedByAbuseReport = isDeletedByAbuseReport;
            return this;
        }

        public CommentEntityBuilder isChosen(final Boolean isChosen) {
            this.isChosen = isChosen;
            return this;
        }

        public CommentEntityBuilder comment(final CommentEntity commentEntity) {
            this.post = commentEntity.getPost();
            this.path = commentEntity.getPath();
            this.replyToPath = commentEntity.getReplyToPath();
            this.authMember = commentEntity.getAuthMember();
            this.likeCount = commentEntity.getLikeCount();
            this.content = commentEntity.getContent();
            this.isDeletedSoftly = commentEntity.getIsDeletedSoftly();
            this.isDeletedByAbuseReport = commentEntity.getIsDeletedByAbuseReport();
            this.isChosen = commentEntity.getIsChosen();
            return this;
        }

        public CommentEntity build() {
            return new CommentEntity(this.post, this.path, this.replyToPath, this.authMember, this.likeCount, this.content, this.isDeletedSoftly, this.isDeletedByAbuseReport, this.isChosen
            );
        }
    }
}
