package kr.modusplant.domains.notification.framework.outbound;

import kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.notification.domain.vo.ActorId;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.port.repository.MemberInfoRepository;
import kr.modusplant.shared.constant.TableName;
import kr.modusplant.shared.kernel.Nickname;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class MemberInfoRepositoryAdapter implements MemberInfoRepository {
    private final MemberJpaRepository memberJpaRepository;

    @Override
    public Nickname getNicknameByActorId(ActorId actorId) {
        return Nickname.create(getMemberEntity(actorId.getValue()).getNickname());
    }

    @Override
    public boolean isWithdrawn(ActorId actorId) {
        return getMemberEntity(actorId.getValue()).getIsWithdrawn();
    }

    @Override
    public boolean isWithdrawn(RecipientId recipientId) {
        return getMemberEntity(recipientId.getValue()).getIsWithdrawn();
    }

    private MemberEntity getMemberEntity(UUID memberUuid) {
        return memberJpaRepository.findByUuid(memberUuid)
                .orElseThrow(() -> new NotFoundEntityException(MemberErrorCode.NOT_FOUND_MEMBER, TableName.SITE_MEMBER));
    }
}
