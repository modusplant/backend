package kr.modusplant.domains.notification.framework.outbound.messaging;

import com.google.firebase.messaging.*;
import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.usecase.port.repository.FcmTokenRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class FcmSenderTest implements NotificationTestUtils {
    private final FirebaseMessaging firebaseMessaging = Mockito.mock(FirebaseMessaging.class);
    private final FcmTokenRepository fcmTokenRepository = Mockito.mock(FcmTokenRepository.class);
    private final FcmSender fcmSender = new FcmSender(firebaseMessaging, fcmTokenRepository);

    @Test
    @DisplayName("토큰이 없으면 전송하지 않기")
    void testSend_givenNotificationWithoutToken_willNotSend() {
        // given
        given(fcmTokenRepository.findTokensByRecipientId(any())).willReturn(List.of());

        // when
        fcmSender.send(createPostLikedUnreadNotification(LocalDateTime.now()));

        // then
        verifyNoInteractions(firebaseMessaging);
    }

    @Test
    @DisplayName("만료된 토큰은 삭제")
    void testSend_givenNotificationWithExpiredToken_willDeleteToken() throws FirebaseMessagingException {
        // given
        String expiredToken = "expired_token";
        given(fcmTokenRepository.findTokensByRecipientId(any())).willReturn(List.of(expiredToken));

        SendResponse failResponse = mock(SendResponse.class);
        FirebaseMessagingException exception = mock(FirebaseMessagingException.class);
        given(failResponse.isSuccessful()).willReturn(false);
        given(failResponse.getException()).willReturn(exception);
        given(exception.getMessagingErrorCode()).willReturn(MessagingErrorCode.UNREGISTERED);

        BatchResponse batchResponse = mock(BatchResponse.class);
        given(batchResponse.getResponses()).willReturn(List.of(failResponse));
        given(firebaseMessaging.sendEachForMulticast(any())).willReturn(batchResponse);

        // when
        fcmSender.send(createPostLikedUnreadNotification(LocalDateTime.now()));

        // then
        verify(fcmTokenRepository).deleteByToken(expiredToken);
    }

}