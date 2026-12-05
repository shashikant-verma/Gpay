package com.flowpay.service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FcmNotificationServiceTest {

    @Mock
    private FcmTokenService fcmTokenService;

    @Mock
    private FirebaseMessaging firebaseMessaging;

    @Test
    void sendPaymentReceivedNotification_sendsMessageWithDemoTitleAndData() throws Exception {
        when(fcmTokenService.getFcmToken(2L)).thenReturn("device-token-abc");
        when(firebaseMessaging.send(any(Message.class))).thenReturn("projects/flowpay/messages/123");

        FcmNotificationService service = new FcmNotificationService(fcmTokenService, firebaseMessaging);
        String result = service.sendPaymentReceivedNotification(
                "SIM-20261204-ABC123",
                2L,
                "john_doe@flowpay",
                new BigDecimal("500.00")
        );

        assertThat(result).isEqualTo("projects/flowpay/messages/123");
        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(firebaseMessaging).send(captor.capture());
        String json = new com.google.gson.Gson().toJson(captor.getValue());
        assertThat(json).contains(FcmNotificationService.DEMO_TITLE);
        assertThat(json).contains("DEMO TRANSACTION — SIMULATED FUNDS ONLY");
        assertThat(json).contains("PAYMENT_RECEIVED");
        assertThat(json).contains("SIM-20261204-ABC123");
        assertThat(json).contains("sandbox");
    }

    @Test
    void sendPaymentReceivedNotification_noToken_skipsSending() throws Exception {
        when(fcmTokenService.getFcmToken(2L)).thenReturn(null);

        FcmNotificationService service = new FcmNotificationService(fcmTokenService, firebaseMessaging);
        String result = service.sendPaymentReceivedNotification(
                "SIM-20261204-ABC123",
                2L,
                "john_doe@flowpay",
                new BigDecimal("500.00")
        );

        assertThat(result).isNull();
        verify(firebaseMessaging, never()).send(any());
    }

    @Test
    void sendPaymentReceivedNotification_unregisteredToken_clearsTokenAndDoesNotThrow() throws Exception {
        when(fcmTokenService.getFcmToken(2L)).thenReturn("stale-token");
        FirebaseMessagingException fcmEx = mock(FirebaseMessagingException.class);
        when(fcmEx.getMessagingErrorCode()).thenReturn(MessagingErrorCode.UNREGISTERED);
        when(firebaseMessaging.send(any(Message.class))).thenThrow(fcmEx);

        FcmNotificationService service = new FcmNotificationService(fcmTokenService, firebaseMessaging);
        String result = service.sendPaymentReceivedNotification(
                "SIM-20261204-ABC123",
                2L,
                "john_doe@flowpay",
                new BigDecimal("250.00")
        );

        assertThat(result).isNull();
        verify(fcmTokenService).clearFcmToken(2L);
    }
}
