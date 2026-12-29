package kr.modusplant.domains.notification.adapter.controller;

import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.port.repository.FcmTokenRepository;
import kr.modusplant.domains.notification.usecase.request.FcmTokenRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class FcmTokenController {
    private final FcmTokenRepository fcmTokenRepository;

    public void register(FcmTokenRequest fcmTokenRequest, UUID currentMemberUuid) {
        fcmTokenRepository.saveOrUpdate(fcmTokenRequest.token(), RecipientId.fromUuid(currentMemberUuid), fcmTokenRequest.platform());
    }
}
