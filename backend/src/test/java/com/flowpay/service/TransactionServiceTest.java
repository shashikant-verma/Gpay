package com.flowpay.service;

import com.flowpay.dto.AuthUserResponse;
import com.flowpay.dto.SignupRequest;
import com.flowpay.dto.TransferRequest;
import com.flowpay.entity.DemoTransaction;
import com.flowpay.entity.TransactionStatus;
import com.flowpay.entity.User;
import com.flowpay.exception.AccountInactiveException;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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

    @Test
    void transferFunds_sameIdempotencyKeyAcrossDifferentUsers_isolatedPerSender() {
        String sharedKey = "ABC123";

        TransactionService.TransferExecutionResult userAResult = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("100.00"), "1234", "From Alice"),
                sharedKey
        );
        assertThat(userAResult.cached()).isFalse();

        TransactionService.TransferExecutionResult userBResult = transactionService.transferFunds(
                recipient.id(),
                new TransferRequest("alice_sender", new BigDecimal("200.00"), "5678", "From Bob"),
                sharedKey
        );
        assertThat(userBResult.cached()).isFalse();
        assertThat(userBResult.response().transactionId())
                .isNotEqualTo(userAResult.response().transactionId());
        assertThat(userBResult.response().sender().handle()).isEqualTo("bob_receiver@flowpay");
        assertThat(userBResult.response().amount()).isEqualTo("200.00");

        TransactionService.TransferExecutionResult userARetry = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("100.00"), "1234", "From Alice"),
                sharedKey
        );
        assertThat(userARetry.cached()).isTrue();
        assertThat(userARetry.response().transactionId())
                .isEqualTo(userAResult.response().transactionId());
        assertThat(userARetry.response().sender().handle()).isEqualTo("alice_sender@flowpay");

        TransactionService.TransferExecutionResult userADifferentKey = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("50.00"), "1234", "Second transfer"),
                "DEF456"
        );
        assertThat(userADifferentKey.cached()).isFalse();
        assertThat(userADifferentKey.response().transactionId())
                .isNotEqualTo(userAResult.response().transactionId());
        assertThat(transactionRepository.count()).isEqualTo(3);
    }

    @Test
    void transferFunds_concurrentIdenticalRequestsFromSameSender_singleDebitAndConsistentResponse() throws Exception {
        int threads = 4;
        String key = "CONC-KEY-1";
        TransferRequest request = new TransferRequest("bob_receiver", new BigDecimal("300.00"), "1234", "Concurrent");

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Callable<TransactionService.TransferExecutionResult>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                tasks.add(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    return transactionService.transferFunds(sender.id(), request, key);
                });
            }
            List<Future<TransactionService.TransferExecutionResult>> futures = new ArrayList<>();
            for (Callable<TransactionService.TransferExecutionResult> task : tasks) {
                futures.add(pool.submit(task));
            }
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<TransactionService.TransferExecutionResult> results = new ArrayList<>();
            for (Future<TransactionService.TransferExecutionResult> future : futures) {
                results.add(future.get(10, TimeUnit.SECONDS));
            }

            String expectedTxId = results.get(0).response().transactionId();
            assertThat(results).allSatisfy(r ->
                    assertThat(r.response().transactionId()).isEqualTo(expectedTxId)
            );
            assertThat(results.stream().filter(r -> !r.cached()).count()).isEqualTo(1);
            assertThat(transactionRepository.count()).isEqualTo(1);
            assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                    .isEqualByComparingTo("9700.00");
            assertThat(userRepository.findById(recipient.id()).orElseThrow().getBalance())
                    .isEqualByComparingTo("10300.00");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void transferFunds_concurrentSameKeyDifferentSenders_isolatedAndBothSucceed() throws Exception {
        String sharedKey = "SHARED-CONC-KEY";
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<TransactionService.TransferExecutionResult> fA = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return transactionService.transferFunds(
                        sender.id(),
                        new TransferRequest("bob_receiver", new BigDecimal("100.00"), "1234", "A->B"),
                        sharedKey
                );
            });
            Future<TransactionService.TransferExecutionResult> fB = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return transactionService.transferFunds(
                        recipient.id(),
                        new TransferRequest("alice_sender", new BigDecimal("250.00"), "5678", "B->A"),
                        sharedKey
                );
            });

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            TransactionService.TransferExecutionResult resA = fA.get(10, TimeUnit.SECONDS);
            TransactionService.TransferExecutionResult resB = fB.get(10, TimeUnit.SECONDS);

            assertThat(resA.cached()).isFalse();
            assertThat(resB.cached()).isFalse();
            assertThat(resA.response().transactionId()).isNotEqualTo(resB.response().transactionId());
            assertThat(transactionRepository.count()).isEqualTo(2);
            assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                    .isEqualByComparingTo("10150.00");
            assertThat(userRepository.findById(recipient.id()).orElseThrow().getBalance())
                    .isEqualByComparingTo("9850.00");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void transferFunds_retryAfterFailedTransfer_executesNormallyAndThenCaches() {
        String key = "RETRY-FAIL-1";

        assertThatThrownBy(() -> transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("500.00"), "9999", "Wrong PIN"),
                key
        )).isInstanceOf(InvalidPinException.class);
        assertThat(transactionRepository.count()).isZero();

        TransactionService.TransferExecutionResult retrySuccess = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("500.00"), "1234", "Fixed PIN"),
                key
        );
        assertThat(retrySuccess.cached()).isFalse();
        assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("9500.00");

        TransactionService.TransferExecutionResult subsequentRetry = transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("500.00"), "1234", "Fixed PIN"),
                key
        );
        assertThat(subsequentRetry.cached()).isTrue();
        assertThat(subsequentRetry.response().transactionId())
                .isEqualTo(retrySuccess.response().transactionId());
        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    @Test
    void transferFunds_inactiveSender_throwsAccountInactiveAndDoesNotDebit() {
        User senderEntity = userRepository.findById(sender.id()).orElseThrow();
        senderEntity.setIsActive(Boolean.FALSE);
        userRepository.save(senderEntity);

        assertThatThrownBy(() -> transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("100.00"), "1234", "Inactive sender"),
                UUID.randomUUID().toString()
        )).isInstanceOf(AccountInactiveException.class);

        assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("10000.00");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    void transferFunds_inactiveRecipient_throwsAccountInactiveAndDoesNotDebit() {
        User recipientEntity = userRepository.findById(recipient.id()).orElseThrow();
        recipientEntity.setIsActive(Boolean.FALSE);
        userRepository.save(recipientEntity);

        assertThatThrownBy(() -> transactionService.transferFunds(
                sender.id(),
                new TransferRequest("bob_receiver", new BigDecimal("100.00"), "1234", "Inactive recipient"),
                UUID.randomUUID().toString()
        )).isInstanceOf(AccountInactiveException.class);

        assertThat(userRepository.findById(sender.id()).orElseThrow().getBalance())
                .isEqualByComparingTo("10000.00");
        assertThat(transactionRepository.count()).isZero();
    }
}
