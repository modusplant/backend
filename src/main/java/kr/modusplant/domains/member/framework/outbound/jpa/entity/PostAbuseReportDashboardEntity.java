package kr.modusplant.domains.member.framework.outbound.jpa.entity;

import jakarta.persistence.*;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import java.time.LocalDateTime;

import static kr.modusplant.shared.constant.TableColumnName.POST_ULID;
import static kr.modusplant.shared.constant.TableColumnName.VER_NUM;
import static kr.modusplant.shared.constant.TableName.COMM_POST_ABUSE_REPORT_DASHBOARD;

@Entity
@Table(name = COMM_POST_ABUSE_REPORT_DASHBOARD)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@ToString
public class PostAbuseReportDashboardEntity {
    @Id
    private String postUlid;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE}, optional = false)
    @JoinColumn(name = POST_ULID, foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT))
    @ToString.Exclude
    private PostEntity post;

    @Column(name = "report_count", nullable = false)
    private Integer reportCount;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AbuseReportStatus status;

    @Column(name = "status_changed_at")
    private LocalDateTime statusChangedAt;

    @Column(name = "first_reported_at")
    private LocalDateTime firstReportedAt;

    @Column(name = "last_reported_at")
    private LocalDateTime lastReportedAt;

    @Column(name = "is_auto_detected", nullable = false)
    private Boolean isAutoDetected;

    @Column(name = "auto_detected_at")
    private LocalDateTime autoDetectedAt;

    @Version
    @Column(name = VER_NUM, nullable = false)
    @ToString.Exclude
    private Long versionNumber;

    public String getETagSource() {
        return getPostUlid() + "-" + getVersionNumber();
    }

    public void increaseReportCount() {
        this.reportCount = this.reportCount + 1;
    }

    public void dismiss() {
        this.status = AbuseReportStatus.DISMISSED;
        this.statusChangedAt = LocalDateTime.now();
    }

    public void approve() {
        this.status = AbuseReportStatus.BLINDED;
        this.statusChangedAt = LocalDateTime.now();
    }

    public void markAsAutoDetected(LocalDateTime autoDetectedAt) {
        this.isAutoDetected = true;
        this.autoDetectedAt = autoDetectedAt;
    }

    public void unmarkAsAutoDetected() {
        this.isAutoDetected = false;
        this.autoDetectedAt = null;
    }

    public void updateFirstReportedAt(LocalDateTime firstReportedAt) {
        this.firstReportedAt = firstReportedAt;
    }

    public void updateLastReportedAt(LocalDateTime lastReportedAt) {
        this.lastReportedAt = lastReportedAt;
    }

    @PrePersist
    public void prePersist() {
        if (this.reportCount == null) {
            this.reportCount = 1;
        }
        if (this.status == null) {
            this.status = AbuseReportStatus.UNCHECKED;
        }
        if (this.isAutoDetected == null) {
            this.isAutoDetected = false;
        }
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;

        if (!(object instanceof PostAbuseReportDashboardEntity that)) return false;

        return new EqualsBuilder()
                .append(getPostUlid(), that.getPostUlid())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getPostUlid()).toHashCode();
    }

    private PostAbuseReportDashboardEntity(PostEntity post, Integer reportCount, AbuseReportStatus status, LocalDateTime statusChangedAt, LocalDateTime firstReportedAt, LocalDateTime lastReportedAt, Boolean isAutoDetected, LocalDateTime autoDetectedAt) {
        this.post = post;
        this.reportCount = reportCount;
        this.status = status;
        this.statusChangedAt = statusChangedAt;
        this.firstReportedAt = firstReportedAt;
        this.lastReportedAt = lastReportedAt;
        this.isAutoDetected = isAutoDetected;
        this.autoDetectedAt = autoDetectedAt;
    }

    public static PostAbuseReportDashboardEntityBuilder builder() {
        return new PostAbuseReportDashboardEntityBuilder();
    }

    public static final class PostAbuseReportDashboardEntityBuilder {
        private PostEntity post;
        private Integer reportCount;
        private AbuseReportStatus status;
        private LocalDateTime statusChangedAt;
        private LocalDateTime firstReportedAt;
        private LocalDateTime lastReportedAt;
        private Boolean isAutoDetected;
        private LocalDateTime autoDetectedAt;

        public PostAbuseReportDashboardEntityBuilder post(final PostEntity post) {
            this.post = post;
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder reportCount(final Integer reportCount) {
            this.reportCount = reportCount;
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder status(final AbuseReportStatus status) {
            this.status = status;
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder statusChangedAt(final LocalDateTime statusChangedAt) {
            this.statusChangedAt = statusChangedAt;
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder firstReportedAt(final LocalDateTime firstReportedAt) {
            this.firstReportedAt = firstReportedAt;
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder lastReportedAt(final LocalDateTime lastReportedAt) {
            this.lastReportedAt = lastReportedAt;
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder postAbuseReportDashboard(final PostAbuseReportDashboardEntity dashboard) {
            this.post = dashboard.getPost();
            this.reportCount = dashboard.getReportCount();
            this.status = dashboard.getStatus();
            this.statusChangedAt = dashboard.getStatusChangedAt();
            this.firstReportedAt = dashboard.getFirstReportedAt();
            this.lastReportedAt = dashboard.getLastReportedAt();
            this.isAutoDetected = dashboard.getIsAutoDetected();
            this.autoDetectedAt = dashboard.getAutoDetectedAt();
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder isAutoDetected(final Boolean isAutoDetected) {
            this.isAutoDetected = isAutoDetected;
            return this;
        }

        public PostAbuseReportDashboardEntityBuilder autoDetectedAt(final LocalDateTime autoDetectedAt) {
            this.autoDetectedAt = autoDetectedAt;
            return this;
        }

        public PostAbuseReportDashboardEntity build() {
            return new PostAbuseReportDashboardEntity(this.post, this.reportCount, this.status, this.statusChangedAt, this.firstReportedAt, this.lastReportedAt, this.isAutoDetected, this.autoDetectedAt);
        }
    }
}
