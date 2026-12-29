package kr.modusplant.domains.member.usecase.port.repository;

import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentId;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectPostId;

public interface ActivitySubjectPostCacheRepository {
    boolean hasChosenCommentWithDifferentPath(ActivitySubjectCommentId activitySubjectCommentId);

    void cacheBeforeChoose(ActivitySubjectCommentId activitySubjectCommentId);

    void removeChooseCacheByCommentId(ActivitySubjectCommentId activitySubjectCommentId);

    void removeChooseCacheByPostId(ActivitySubjectPostId activitySubjectPostId);
}
