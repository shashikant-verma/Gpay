package com.flowpay.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class AsyncNotificationService {

    private static final Logger log = LoggerFactory.getLogger(AsyncNotificationService.class);

    private final FcmNotificationService fcmNotificationService;

    public AsyncNotificationService(FcmNotificationService fcmNotificationService) {
        this.fcmNotificationService = fcmNotificationService;
    }

    @Async("notificationTaskExecutor")
    public void sendPaymentNotificationAsync(
            String transactionId,
            Long recipientId,
            String senderHandle,
            BigDecimal amount
    ) {
        try {
            fcmNotificationService.sendPaymentReceivedNotification(
                    transactionId,
                    recipientId,
                    senderHandle,
                    amount
            );
        } catch (Exception ex) {
            log.error("[FCM] Async notification dispatch failed for tx={}: {}", transactionId, ex.getMessage());
        }
    }
}
