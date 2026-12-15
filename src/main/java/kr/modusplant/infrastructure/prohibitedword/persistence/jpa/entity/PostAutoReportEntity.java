package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity;

import jakarta.persistence.*;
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
public class PostAutoReportEntity {
    @Id
    @Column(name = POST_ULID, nullable = false, length = 26)
    private String postUlid;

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

        if (!(object instanceof PostAutoReportEntity that)) return false;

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

    private PostAutoReportEntity(String postUlid, Integer score, List<MatchedWordEntityRecord> matchedWords, LocalDateTime detectedAt) {
        this.postUlid = postUlid;
        this.score = score;
        this.matchedWords = matchedWords;
        this.detectedAt = detectedAt;
    }

    public static PostAutoReportEntityBuilder builder() {
        return new PostAutoReportEntityBuilder();
    }

    public static final class PostAutoReportEntityBuilder {
        private String postUlid;
        private Integer score;
        private List<MatchedWordEntityRecord> matchedWords;
        private LocalDateTime detectedAt;

        public PostAutoReportEntityBuilder postUlid(final String postUlid) {
            this.postUlid = postUlid;
            return this;
        }

        public PostAutoReportEntityBuilder score(final Integer score) {
            this.score = score;
            return this;
        }

        public PostAutoReportEntityBuilder matchedWords(final List<MatchedWordEntityRecord> matchedWords) {
            this.matchedWords = matchedWords;
            return this;
        }

        public PostAutoReportEntityBuilder detectedAt(final LocalDateTime detectedAt) {
            this.detectedAt = detectedAt;
            return this;
        }

        public PostAutoReportEntity build() {
            return new PostAutoReportEntity(this.postUlid, this.score, this.matchedWords, this.detectedAt);
        }
    }
}
