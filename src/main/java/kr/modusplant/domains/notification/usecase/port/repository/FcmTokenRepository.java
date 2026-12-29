package kr.modusplant.domains.notification.usecase.port.repository;

import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.shared.enums.Platform;

import java.util.List;

public interface FcmTokenRepository {
    void saveOrUpdate(String token, RecipientId recipientId, Platform platform);

    List<String> findTokensByRecipientId(RecipientId recipientId);

    void deleteByToken(String token);
}
