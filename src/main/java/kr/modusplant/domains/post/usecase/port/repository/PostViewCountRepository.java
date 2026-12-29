package kr.modusplant.domains.post.usecase.port.repository;

import kr.modusplant.domains.post.domain.vo.PostId;

import java.util.Map;

public interface PostViewCountRepository {
    Long read(PostId postId);

    Long increaseIfPresent(PostId postId);

    Long increaseFromBase(PostId postId, Long baseViewCount);

    void writeIfAbsent(PostId postId, Long viewCount);

    Map<PostId, Long> findAll();

    void remove(PostId postId);
}
