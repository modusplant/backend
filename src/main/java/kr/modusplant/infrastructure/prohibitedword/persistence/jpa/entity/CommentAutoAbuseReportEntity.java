package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity;

import jakarta.persistence.*;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoAbuseReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.record.MatchedWordEntityRecord;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

import static kr.modusplant.shared.constant.TableColumnName.PATH;
import static kr.modusplant.shared.constant.TableColumnName.POST_ULID;
import static kr.modusplant.shared.constant.TableName.COMM_COMMENT_AUTO_ABU_REP;

@Entity
@Table(name = COMM_COMMENT_AUTO_ABU_REP)
@IdClass(CommentAutoAbuseReportCompositeKey.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@ToString
public class CommentAutoAbuseReportEntity {
    @Id
    @Column(name = POST_ULID, nullable = false, length = 26)
    private String postUlid;

    @Id
    @Column(name = PATH, nullable = false, columnDefinition = "text")
    private String path;

    @Column(name = "score", nullable = false)
    private Integer score;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matched_words", nullable = false)
    private List<MatchedWordEntityRecord> matchedWords;

    @Column(name = "detected_at", nullable = false)
    private LocalDateTime detectedAt;

    public void overwriteDetectionFields(
            Integer score, List<MatchedWordEntityRecord> matchedWords, LocalDateTime detectedAt) {
        this.score = score;
        this.matchedWords = matchedWords;
        this.detectedAt = detectedAt;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;

        if (!(object instanceof CommentAutoAbuseReportEntity that)) return false;

        return new EqualsBuilder()
                .append(getPostUlid(), that.getPostUlid())
                .append(getPath(), that.getPath())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getPostUlid())
                .append(getPath())
                .toHashCode();
    }

    private CommentAutoAbuseReportEntity(String postUlid, String path, Integer score, List<MatchedWordEntityRecord> matchedWords, LocalDateTime detectedAt) {
        this.postUlid = postUlid;
        this.path = path;
        this.score = score;
        this.matchedWords = matchedWords;
        this.detectedAt = detectedAt;
    }

    public static CommentAutoAbuseReportEntityBuilder builder() {
        return new CommentAutoAbuseReportEntityBuilder();
    }

    public static final class CommentAutoAbuseReportEntityBuilder {
        private String postUlid;
        private String path;
        private Integer score;
        private List<MatchedWordEntityRecord> matchedWords;
        private LocalDateTime detectedAt;

        public CommentAutoAbuseReportEntityBuilder postUlid(final String postUlid) {
            this.postUlid = postUlid;
            return this;
        }

        public CommentAutoAbuseReportEntityBuilder path(final String path) {
            this.path = path;
            return this;
        }

        public CommentAutoAbuseReportEntityBuilder score(final Integer score) {
            this.score = score;
            return this;
        }

        public CommentAutoAbuseReportEntityBuilder matchedWords(final List<MatchedWordEntityRecord> matchedWords) {
            this.matchedWords = matchedWords;
            return this;
        }

        public CommentAutoAbuseReportEntityBuilder detectedAt(final LocalDateTime detectedAt) {
            this.detectedAt = detectedAt;
            return this;
        }

        public CommentAutoAbuseReportEntity build() {
            return new CommentAutoAbuseReportEntity(this.postUlid, this.path, this.score, this.matchedWords, this.detectedAt);
        }
    }
}
