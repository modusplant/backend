package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

import static kr.modusplant.shared.constant.TableColumnName.POST_ULID;
import static kr.modusplant.shared.constant.TableName.COMM_POST_AUTO_ABU_REP;

@Entity
@Table(name = COMM_POST_AUTO_ABU_REP)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@ToString
public class PostAutoAbuseReportEntity {
    @Id
    @Column(name = POST_ULID, nullable = false, length = 26)
    private String postUlid;

    @Column(name = "score", nullable = false)
    private Integer score;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matched_words", nullable = false)
    private List<MatchedWordEntityRecord> matchedWords;

    @Column(name = "analyzed_at", nullable = false)
    private LocalDateTime analyzedAt;

    public void overwriteAnalysisFields(
            Integer score, List<MatchedWordEntityRecord> matchedWords, LocalDateTime analyzedAt) {
        this.score = score;
        this.matchedWords = matchedWords;
        this.analyzedAt = analyzedAt;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;

        if (!(object instanceof PostAutoAbuseReportEntity that)) return false;

        return new EqualsBuilder()
                .append(getPostUlid(), that.getPostUlid())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getPostUlid())
                .toHashCode();
    }

    private PostAutoAbuseReportEntity(String postUlid, Integer score, List<MatchedWordEntityRecord> matchedWords, LocalDateTime analyzedAt) {
        this.postUlid = postUlid;
        this.score = score;
        this.matchedWords = matchedWords;
        this.analyzedAt = analyzedAt;
    }

    public static PostAutoAbuseReportEntityBuilder builder() {
        return new PostAutoAbuseReportEntityBuilder();
    }

    public static final class PostAutoAbuseReportEntityBuilder {
        private String postUlid;
        private Integer score;
        private List<MatchedWordEntityRecord> matchedWords;
        private LocalDateTime analyzedAt;

        public PostAutoAbuseReportEntityBuilder postUlid(final String postUlid) {
            this.postUlid = postUlid;
            return this;
        }

        public PostAutoAbuseReportEntityBuilder score(final Integer score) {
            this.score = score;
            return this;
        }

        public PostAutoAbuseReportEntityBuilder matchedWords(final List<MatchedWordEntityRecord> matchedWords) {
            this.matchedWords = matchedWords;
            return this;
        }

        public PostAutoAbuseReportEntityBuilder analyzedAt(final LocalDateTime analyzedAt) {
            this.analyzedAt = analyzedAt;
            return this;
        }

        public PostAutoAbuseReportEntity build() {
            return new PostAutoAbuseReportEntity(this.postUlid, this.score, this.matchedWords, this.analyzedAt);
        }
    }
}
