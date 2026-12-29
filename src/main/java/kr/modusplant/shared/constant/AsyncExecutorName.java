package kr.modusplant.shared.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AsyncExecutorName {
    public static final String ASYNC_DEFAULT_EXECUTOR = "asyncDefaultExecutor";

    public static final String MEMBER_DOMAIN_EXECUTOR = "memberDomainExecutor";
    public static final String POST_DOMAIN_EXECUTOR = "postDomainExecutor";
    public static final String COMMENT_DOMAIN_EXECUTOR = "commentDomainExecutor";
    public static final String SOCIAL_DOMAIN_EXECUTOR = "socialDomainExecutor";
    public static final String NOTIFICATION_DOMAIN_EXECUTOR = "notificationExecutor";

    public static final String AWS_EXECUTOR = "awsExecutor";
    public static final String REDIS_EXECUTOR = "redisExecutor";
    public static final String JWT_EXECUTOR = "jwtExecutor";
    public static final String PROHIBITED_WORD_EXECUTOR = "prohibitedWordExecutor";
}
