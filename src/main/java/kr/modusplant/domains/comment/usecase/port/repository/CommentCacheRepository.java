package kr.modusplant.domains.comment.usecase.port.repository;

import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;

import java.util.Optional;
import java.util.function.IntSupplier;

public interface CommentCacheRepository {

    /**
     * 요청의 멱등성 마커와 등록할 댓글의 경로를 함께 예약한다.
     *
     * @param getMaximumSiblingPathOrderFromDB 형제 순서 카운터가 캐시에 없을 때에만 호출된다.
     * @return 중복 요청이면 {@link Optional#empty()}
     */
    Optional<CommentPath> reservePathWithIdempotencyMarker(ParentPostId parentPostId,
                                                           CommentPath requestedPath,
                                                           CommentAuthorId commentAuthorId,
                                                           IntSupplier getMaximumSiblingPathOrderFromDB);

    void removeIdempotencyMarker(ParentPostId parentPostId, CommentPath requestedPath, CommentAuthorId commentAuthorId);

    void removeAllByPostId(ParentPostId parentPostId);

    /**
     * 모든 게시글의 댓글 캐시를 제거한다.
     *
     * @return 제거된 캐시 키의 개수
     */
    long removeAll();
}
