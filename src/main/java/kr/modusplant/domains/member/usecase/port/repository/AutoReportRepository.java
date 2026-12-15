package kr.modusplant.domains.member.usecase.port.repository;

import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentId;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectPostId;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordDetectionResult;

public interface AutoReportRepository {
    void autoReportPostAbuse(ActivitySubjectPostId postId, ProhibitedWordDetectionResult detectionResult);

    void autoReportCommentAbuse(ActivitySubjectCommentId commentId, ProhibitedWordDetectionResult detectionResult);
}
