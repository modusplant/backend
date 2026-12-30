package kr.modusplant.domains.comment.framework.outbound.jpa.repository;

import kr.modusplant.domains.comment.framework.outbound.jpa.compositekey.CommentCompositeKey;
import kr.modusplant.domains.comment.framework.outbound.jpa.entity.CommentEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CommentJpaRepository extends JpaRepository<CommentEntity, CommentCompositeKey> {
    Optional<CommentEntity> findByPostUlidAndPath(String postUlid, String path);

    Optional<CommentEntity> findFirstByPostUlidAndIsChosenTrue(String postUlid);

    List<CommentEntity> findByPost(PostEntity post);

    List<CommentEntity> findByAuthMember(MemberEntity authMember);

    List<CommentEntity> findByContent(String content);

    boolean existsByPostUlidAndPath(String postUlid, String path);

    boolean existsByPostUlidAndPathAndAuthMemberUuid(String postUlid, String path, UUID authMemberUuid);
}
