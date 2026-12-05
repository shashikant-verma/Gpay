package com.flowpay.service;

import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Service
public class FcmNotificationService {

    private static final Logger log = LoggerFactory.getLogger(FcmNotificationService.class);
    public static final String DEMO_TITLE = "[DEMO] Payment Received";
    public static final String DEMO_DISCLAIMER = "DEMO TRANSACTION — SIMULATED FUNDS ONLY";
    public static final String ANDROID_CHANNEL_ID = "flowpay_channel";

    private final FcmTokenService fcmTokenService;
    private final FirebaseMessaging firebaseMessaging;

    public FcmNotificationService(
            FcmTokenService fcmTokenService,
            @Autowired(required = false) FirebaseMessaging firebaseMessaging
    ) {
        this.fcmTokenService = fcmTokenService;
        this.firebaseMessaging = firebaseMessaging;
    }

    public String sendPaymentReceivedNotification(
            String transactionId,
            Long recipientId,
            String senderHandle,
            BigDecimal amount
    ) {
        String fcmToken = fcmTokenService.getFcmToken(recipientId);
        if (fcmToken == null) {
            log.info("[FCM] Skipping notification for tx={} recipientId={}: no FCM token registered",
                    transactionId, recipientId);
            return null;
        }

        if (firebaseMessaging == null) {
            log.info("[FCM] Skipping notification for tx={} recipientId={}: FirebaseMessaging is not configured",
                    transactionId, recipientId);
            return null;
        }

        Message message = buildPaymentReceivedMessage(fcmToken, transactionId, senderHandle, amount);
        try {
            String messageId = firebaseMessaging.send(message);
            log.info("[FCM] Notification sent for tx={} recipientId={} messageId={}",
                    transactionId, recipientId, messageId);
            return messageId;
        } catch (FirebaseMessagingException ex) {
            MessagingErrorCode errorCode = ex.getMessagingErrorCode();
            log.error("[FCM] Failed to send notification for tx={} recipientId={} code={} error={}",
                    transactionId, recipientId, errorCode, ex.getMessage());

            if (errorCode == MessagingErrorCode.UNREGISTERED
                    || errorCode == MessagingErrorCode.INVALID_ARGUMENT) {
                fcmTokenService.clearFcmToken(recipientId);
            }
            return null;
        } catch (Exception ex) {
            log.error("[FCM] Unexpected error sending notification for tx={} recipientId={}: {}",
                    transactionId, recipientId, ex.getMessage());
            return null;
        }
    }

    public Message buildPaymentReceivedMessage(
            String fcmToken,
            String transactionId,
            String senderHandle,
            BigDecimal amount
    ) {
        String formattedAmount = MoneyFormatter.format(amount);
        String body = String.format("Received ₹%s from %s — %s", formattedAmount, senderHandle, DEMO_DISCLAIMER);

        return Message.builder()
                .setToken(fcmToken)
                .setNotification(Notification.builder()
                        .setTitle(DEMO_TITLE)
                        .setBody(body)
                        .build())
                .putAllData(Map.of(
                        "type", "PAYMENT_RECEIVED",
                        "transactionId", transactionId,
                        "senderHandle", senderHandle,
                        "amount", formattedAmount,
                        "timestamp", Instant.now().toString(),
                        "disclaimer", DEMO_DISCLAIMER,
                        "sandbox", "true"
                ))
                .setAndroidConfig(AndroidConfig.builder()
                        .setPriority(AndroidConfig.Priority.HIGH)
                        .setNotification(AndroidNotification.builder()
                                .setChannelId(ANDROID_CHANNEL_ID)
                                .setSound("default")
                                .setColor("#1A73E8")
                                .build())
                        .build())
                .build();
    }
}
