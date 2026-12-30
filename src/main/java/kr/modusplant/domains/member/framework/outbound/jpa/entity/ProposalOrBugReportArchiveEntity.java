package kr.modusplant.domains.member.framework.outbound.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import java.time.LocalDateTime;
import java.util.UUID;

import static kr.modusplant.shared.constant.TableColumnName.*;
import static kr.modusplant.shared.constant.TableName.PROP_BUG_REP_ARCHIVE;

@Entity
@Table(name = PROP_BUG_REP_ARCHIVE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@ToString
public class ProposalOrBugReportArchiveEntity {
    @Id
    @Column(nullable = false, updatable = false)
    private String ulid;

    @Column(name = MEMB_UUID)
    private UUID memberUuid;

    @Column(nullable = false, length = 60)
    private String title;

    @Column(nullable = false, length = 600)
    private String content;

    @Column(name = CREATED_AT, nullable = false)
    private LocalDateTime createdAt;

    @Column(name = CHECKED_AT, nullable = false)
    private LocalDateTime checkedAt;

    @Column(name = ARCHIVED_AT, nullable = false)
    private LocalDateTime archivedAt;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProposalOrBugReportArchiveEntity that)) return false;
        return new EqualsBuilder().append(getUlid(), that.getUlid()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getUlid()).toHashCode();
    }

    private ProposalOrBugReportArchiveEntity(String ulid, UUID memberUuid, String title, String content,
                                             LocalDateTime createdAt, LocalDateTime checkedAt, LocalDateTime archivedAt) {
        this.ulid = ulid;
        this.memberUuid = memberUuid;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
        this.checkedAt = checkedAt;
        this.archivedAt = archivedAt;
    }

    public static ProposalOrBugReportArchiveEntityBuilder builder() {
        return new ProposalOrBugReportArchiveEntityBuilder();
    }

    public static final class ProposalOrBugReportArchiveEntityBuilder {
        private String ulid;
        private UUID memberUuid;
        private String title;
        private String content;
        private LocalDateTime createdAt;
        private LocalDateTime checkedAt;
        private LocalDateTime archivedAt;

        public ProposalOrBugReportArchiveEntityBuilder ulid(final String ulid) {
            this.ulid = ulid;
            return this;
        }

        public ProposalOrBugReportArchiveEntityBuilder memberUuid(final UUID memberUuid) {
            this.memberUuid = memberUuid;
            return this;
        }

        public ProposalOrBugReportArchiveEntityBuilder title(final String title) {
            this.title = title;
            return this;
        }

        public ProposalOrBugReportArchiveEntityBuilder content(final String content) {
            this.content = content;
            return this;
        }

        public ProposalOrBugReportArchiveEntityBuilder createdAt(final LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ProposalOrBugReportArchiveEntityBuilder checkedAt(final LocalDateTime checkedAt) {
            this.checkedAt = checkedAt;
            return this;
        }

        public ProposalOrBugReportArchiveEntityBuilder archivedAt(final LocalDateTime archivedAt) {
            this.archivedAt = archivedAt;
            return this;
        }

        public ProposalOrBugReportArchiveEntityBuilder proposalOrBugReportArchive(final ProposalOrBugReportArchiveEntity proposalOrBugReportArchive) {
            this.ulid = proposalOrBugReportArchive.ulid;
            this.memberUuid = proposalOrBugReportArchive.memberUuid;
            this.title = proposalOrBugReportArchive.title;
            this.content = proposalOrBugReportArchive.content;
            this.createdAt = proposalOrBugReportArchive.createdAt;
            this.checkedAt = proposalOrBugReportArchive.checkedAt;
            this.archivedAt = proposalOrBugReportArchive.archivedAt;
            return this;
        }

        public ProposalOrBugReportArchiveEntity build() {
            return new ProposalOrBugReportArchiveEntity(this.ulid, this.memberUuid, this.title, this.content,
                    this.createdAt, this.checkedAt, this.archivedAt);
        }
    }
}
