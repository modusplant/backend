package kr.modusplant.domains.notification.domain.vo;

import kr.modusplant.domains.notification.domain.exception.EmptyValueException;
import kr.modusplant.domains.notification.domain.exception.enums.NotificationErrorCode;
import kr.modusplant.shared.exception.InvalidValueException;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

import static kr.modusplant.shared.constant.Regex.PATTERN_MATERIALIZED_PATH;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CommentPath {
    private final String path;

    public static CommentPath create(String path) {
        validateSource(path);
        return new CommentPath(path);
    }

    /**
     * @param source 의 형식은 반드시 숫자와 점(.)의 연속물이어야 합니다.
     */
    public static void validateSource(String source) {
        if (source == null || source.isBlank()) {
            throw new EmptyValueException(NotificationErrorCode.EMPTY_COMMENT_PATH);
        }
        if (!PATTERN_MATERIALIZED_PATH.matcher(source).matches() || source.charAt(0) == '0' || source.contains(".0")) {
            throw new InvalidValueException(NotificationErrorCode.INVALID_COMMENT_PATH, "commentPath");
        }
    }

    public CommentPath extractParentPath() {
        int idx = path.lastIndexOf('.');
        if (idx == -1) {
            throw new InvalidValueException(NotificationErrorCode.NOT_EXIST_PARENT_COMMENT, "commentPath");
        }
        return CommentPath.create(path.substring(0,idx));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof CommentPath commentPath)) return false;

        return new EqualsBuilder()
                .append(getPath(), commentPath.getPath())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getPath()).toHashCode();
    }
}
