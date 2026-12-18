package kr.modusplant.domains.comment.usecase.port.repository;

import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;

import java.util.Optional;
import java.util.function.IntSupplier;

public interface CommentCacheRepository {

    /**
     * @param getMaximumSiblingPathOrderFromDB 형제 순서 카운터가 캐시에 없을 때에만 호출된다.
     * @return 중복 요청이면 {@link Optional#empty()}
     */
    Optional<CommentPath> reservePath(ParentPostId parentPostId,
                                      CommentPath requestedPath,
                                      CommentAuthorId commentAuthorId,
                                      IntSupplier getMaximumSiblingPathOrderFromDB);

    void removeIdempotencyMarker(ParentPostId parentPostId, CommentPath requestedPath, CommentAuthorId commentAuthorId);

    /**
     * @return 만료된 캐시 키의 개수
     */
    long evictAllPathCaches();
}
