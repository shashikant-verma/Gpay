package com.flowpay.service;

import com.flowpay.dto.AuthUserResponse;
import com.flowpay.dto.SignupRequest;
import com.flowpay.dto.TransferRequest;
import com.flowpay.entity.DemoTransaction;
import com.flowpay.entity.TransactionStatus;
import com.flowpay.exception.InsufficientBalanceException;
import com.flowpay.exception.InvalidPinException;
import com.flowpay.exception.UserNotFoundException;
import com.flowpay.repository.DemoTransactionRepository;
import com.flowpay.repository.IdempotencyKeyRepository;
import com.flowpay.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class TransactionServiceTest {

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

    private AuthUserResponse sender;
    private AuthUserResponse recipient;

    @BeforeEach
    void setUp() {
        idempotencyKeyRepository.deleteAll();
        transactionRepository.deleteAll();
        userRepository.deleteAll();

        sender = userService.signup(new SignupRequest("Alice Sender", "+919800000001", "1234"));
        recipient = userService.signup(new SignupRequest("Bob Receiver", "+919800000002", "5678"));
    }

    @Test
    void transferFunds_success_updatesBalancesAndRecordsSnapshots() {
        String idempotencyKey = UUID.randomUUID().toString();
        TransactionService.TransferExecutionResult result = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("500.00"), "1234", "Lunch"),
                idempotencyKey
        );

        assertThat(result.cached()).isFalse();
        assertThat(result.response().transactionId()).startsWith("SIM-");
        assertThat(result.response().sender().balanceAfter()).isEqualTo("9500.00");
        assertThat(result.response().recipient().balanceAfter()).isEqualTo("10500.00");
        assertThat(result.response().status()).isEqualTo("SUCCESS");

        DemoTransaction saved = transactionRepository.findByReferenceIdWithUsers(result.response().transactionId())
                .orElseThrow();
        assertThat(saved.getSenderBalanceBefore()).isEqualByComparingTo("10000.00");
        assertThat(saved.getSenderBalanceAfter()).isEqualByComparingTo("9500.00");
        assertThat(saved.getRecipientBalanceBefore()).isEqualByComparingTo("10000.00");
        assertThat(saved.getRecipientBalanceAfter()).isEqualByComparingTo("10500.00");
        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
    }

    @Test
    void transferFunds_duplicateIdempotencyKey_returnsCachedWithoutDoubleDebit() {
        String idempotencyKey = UUID.randomUUID().toString();
        TransferRequest request = new TransferRequest("bob_receiver@flowpay", new BigDecimal("250.00"), "1234", "Coffee");

        TransactionService.TransferExecutionResult first =
                transactionService.transferFunds(sender.id(), request, idempotencyKey);
        TransactionService.TransferExecutionResult second =
                transactionService.transferFunds(sender.id(), request, idempotencyKey);

        assertThat(first.cached()).isFalse();
        assertThat(second.cached()).isTrue();
        assertThat(second.response().transactionId()).isEqualTo(first.response().transactionId());

        assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("9750.00");
        assertThat(userRepository.findById(recipient.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("10250.00");
        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    @Test
    void transferFunds_insufficientBalance_rollsBackAtomically() {
        assertThatThrownBy(() -> transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("15000.00"), "1234", "Too much"),
                UUID.randomUUID().toString()
        )).isInstanceOf(InsufficientBalanceException.class);

        assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("10000.00");
        assertThat(userRepository.findById(recipient.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("10000.00");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    void transferFunds_invalidPin_throwsInvalidPinAndDoesNotDebit() {
        assertThatThrownBy(() -> transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("100.00"), "9999", "Bad PIN"),
                UUID.randomUUID().toString()
        )).isInstanceOf(InvalidPinException.class);

        assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("10000.00");
    }

    @Test
    void transferFunds_unknownRecipient_throwsUserNotFound() {
        assertThatThrownBy(() -> transactionService.transferFunds(
                sender.id(),
                new TransferRequest("nobody_here", new BigDecimal("100.00"), "1234", "Missing"),
                UUID.randomUUID().toString()
        )).isInstanceOf(UserNotFoundException.class);
    }
}
