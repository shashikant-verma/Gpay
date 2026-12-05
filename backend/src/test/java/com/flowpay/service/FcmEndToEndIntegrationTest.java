package com.flowpay.service;

import com.flowpay.dto.AuthUserResponse;
import com.flowpay.dto.SigninRequest;
import com.flowpay.dto.SignupRequest;
import com.flowpay.dto.TransferRequest;
import com.flowpay.exception.InsufficientBalanceException;
import com.flowpay.repository.DemoTransactionRepository;
import com.flowpay.repository.IdempotencyKeyRepository;
import com.flowpay.repository.UserRepository;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class FcmEndToEndIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DemoTransactionRepository transactionRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @MockitoBean
    private FirebaseMessaging firebaseMessaging;

    private AuthUserResponse sender;
    private AuthUserResponse recipient;

    @BeforeEach
    void cleanDatabase() {
        idempotencyKeyRepository.deleteAll();
        transactionRepository.deleteAll();
        userRepository.deleteAll();

        sender = userService.signup(new SignupRequest("Alice Sender", "+919811111101", "1234"));
        recipient = userService.signup(new SignupRequest("Bob Receiver", "+919811111102", "5678"));
        userService.signin(new SigninRequest("+919811111102", "5678", "bob-fcm-token-xyz"));
    }

    @Test
    void transferFunds_triggersAsyncFcmNotificationToRecipient() throws Exception {
        when(firebaseMessaging.send(any(Message.class))).thenReturn("projects/flowpay/messages/e2e-1");

        TransactionService.TransferExecutionResult result = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("350.00"), "1234", "Coffee"),
                UUID.randomUUID().toString()
        );

        assertThat(result.response().status()).isEqualTo("SUCCESS");
        verify(firebaseMessaging, timeout(3000).times(1)).send(any(Message.class));
    }

    @Test
    void transferFunds_rolledBack_neverTriggersNotification() throws Exception {
        assertThatThrownBy(() -> transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("25000.00"), "1234", "Too large"),
                UUID.randomUUID().toString()
        )).isInstanceOf(InsufficientBalanceException.class);

        verify(firebaseMessaging, after(300).never()).send(any(Message.class));
    }

    @Test
    void transferFunds_idempotentRetry_sendsOnlyOneNotification() throws Exception {
        when(firebaseMessaging.send(any(Message.class))).thenReturn("projects/flowpay/messages/e2e-2");
        String idempotencyKey = UUID.randomUUID().toString();
        TransferRequest request = new TransferRequest("bob_receiver", new BigDecimal("100.00"), "1234", "Retry");

        TransactionService.TransferExecutionResult first =
                transactionService.transferFunds(sender.id(), request, idempotencyKey);
        TransactionService.TransferExecutionResult second =
                transactionService.transferFunds(sender.id(), request, idempotencyKey);

        assertThat(first.cached()).isFalse();
        assertThat(second.cached()).isTrue();
        verify(firebaseMessaging, timeout(3000).times(1)).send(any(Message.class));
        verify(firebaseMessaging, after(300).times(1)).send(any(Message.class));
    }

    @Test
    void transferFunds_firebaseFailure_doesNotFailOrRollbackTransaction() throws Exception {
        FirebaseMessagingException fcmEx = mock(FirebaseMessagingException.class);
        when(fcmEx.getMessagingErrorCode()).thenReturn(MessagingErrorCode.UNAVAILABLE);
        when(firebaseMessaging.send(any(Message.class))).thenThrow(fcmEx);

        TransactionService.TransferExecutionResult result = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("200.00"), "1234", "Resilient"),
                UUID.randomUUID().toString()
        );

        assertThat(result.response().status()).isEqualTo("SUCCESS");
        verify(firebaseMessaging, timeout(3000).times(1)).send(any(Message.class));
        assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("9800.00");
        assertThat(userRepository.findById(recipient.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("10200.00");
    }

    @Test
    void transferFunds_asyncDispatch_doesNotBlockCaller() throws Exception {
        when(firebaseMessaging.send(any(Message.class))).thenAnswer(invocation -> {
            Thread.sleep(1000);
            return "projects/flowpay/messages/slow-1";
        });

        long startNanos = System.nanoTime();
        TransactionService.TransferExecutionResult result = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("150.00"), "1234", "Async timing"),
                UUID.randomUUID().toString()
        );
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;

        assertThat(result.response().status()).isEqualTo("SUCCESS");
        assertThat(elapsedMs).isLessThan(800L);
        verify(firebaseMessaging, timeout(3000).times(1)).send(any(Message.class));
    }
}
