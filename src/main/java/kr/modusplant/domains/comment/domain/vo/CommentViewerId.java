package kr.modusplant.domains.comment.domain.vo;

import kr.modusplant.domains.comment.domain.vo.nullobject.EmptyCommentViewerId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import java.util.UUID;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED, force = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CommentViewerId {
    private final UUID value;

    public static CommentViewerId create(UUID uuid) {
        if (uuid == null) {
            return EmptyCommentViewerId.create();
        }
        return new CommentViewerId(uuid);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof CommentViewerId commentViewerId)) return false;

        return new EqualsBuilder().append(getValue(), commentViewerId.getValue()).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(getValue()).toHashCode();
    }
}
