package kr.modusplant.domains.comment.framework.outbound.jpa.repository;

import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.usecase.port.repository.CommentAuthorRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CommentAuthorRepositoryJpaAdapter implements CommentAuthorRepository {
    private final MemberJpaRepository memberRepository;

    @Override
    public boolean isExists(CommentAuthorId commentAuthorId) {
        return memberRepository.existsById(commentAuthorId.getValue());
    }
}
