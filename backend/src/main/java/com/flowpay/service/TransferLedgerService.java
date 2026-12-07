package com.flowpay.service;

import com.flowpay.dto.TransferRequest;
import com.flowpay.dto.TransferResponse;
import com.flowpay.entity.DemoTransaction;
import com.flowpay.entity.TransactionStatus;
import com.flowpay.entity.User;
import com.flowpay.exception.AccountInactiveException;
import com.flowpay.exception.InsufficientBalanceException;
import com.flowpay.exception.InvalidPinException;
import com.flowpay.exception.InvalidTransferException;
import com.flowpay.exception.UserNotFoundException;
import com.flowpay.repository.DemoTransactionRepository;
import com.flowpay.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.util.Optional;

@Service
public class TransferLedgerService {

    private static final Logger auditLog = LoggerFactory.getLogger("AUDIT");
    public static final String SANDBOX_DISCLAIMER = "DEMO TRANSACTION — SIMULATED FUNDS ONLY";
    private static final DateTimeFormatter REF_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private static final SecureRandom RANDOM = new SecureRandom();

    public record LedgerTransferResult(TransferResponse response, boolean duplicate) {
    }

    private final UserRepository userRepository;
    private final DemoTransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    public TransferLedgerService(
            UserRepository userRepository,
            DemoTransactionRepository transactionRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public LedgerTransferResult executeAtomicTransfer(
            Long senderId,
            Long recipientId,
            TransferRequest request,
            String idempotencyKey
    ) {
        if (senderId.equals(recipientId)) {
            throw new InvalidTransferException("Sender and recipient cannot be the same account.");
        }

        // Lock accounts in deterministic ID order to prevent deadlocks on concurrent transfers.
        Long firstLockId = Math.min(senderId, recipientId);
        Long secondLockId = Math.max(senderId, recipientId);

        User firstLocked = userRepository.findByIdForUpdate(firstLockId)
                .orElseThrow(() -> new UserNotFoundException("USER_NOT_FOUND", "Account not found."));
        User secondLocked = userRepository.findByIdForUpdate(secondLockId)
                .orElseThrow(() -> new UserNotFoundException("RECIPIENT_NOT_FOUND", "Recipient account not found."));

        User sender = firstLocked.getId().equals(senderId) ? firstLocked : secondLocked;
        User recipient = firstLocked.getId().equals(recipientId) ? firstLocked : secondLocked;

        if (!Boolean.TRUE.equals(sender.getIsActive())) {
            throw new AccountInactiveException("Sender account is inactive.");
        }
        if (!Boolean.TRUE.equals(recipient.getIsActive())) {
            throw new AccountInactiveException("Recipient account is inactive.");
        }

        if (idempotencyKey != null) {
            Optional<DemoTransaction> existingTx =
                    transactionRepository.findBySenderIdAndIdempotencyKey(senderId, idempotencyKey);
            if (existingTx.isPresent()) {
                return new LedgerTransferResult(toTransferResponse(existingTx.get()), true);
            }
        }

        if (!passwordEncoder.matches(request.pin(), sender.getPinHash())) {
            throw new InvalidPinException("PIN is incorrect. Please try again.");
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal senderBefore = sender.getBalance().setScale(2, RoundingMode.HALF_UP);
        BigDecimal recipientBefore = recipient.getBalance().setScale(2, RoundingMode.HALF_UP);

        if (senderBefore.compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    String.format(
                            "Your balance (₹%s) is less than the requested amount (₹%s).",
                            MoneyFormatter.format(senderBefore),
                            MoneyFormatter.format(amount)
                    ),
                    senderBefore
            );
        }

        BigDecimal senderAfter = senderBefore.subtract(amount);
        BigDecimal recipientAfter = recipientBefore.add(amount);

        sender.setBalance(senderAfter);
        recipient.setBalance(recipientAfter);
        userRepository.save(sender);
        userRepository.save(recipient);

        DemoTransaction tx = new DemoTransaction();
        tx.setReferenceId(generateReferenceId());
        tx.setSender(sender);
        tx.setRecipient(recipient);
        tx.setAmount(amount);
        tx.setDescription(request.description() == null ? null : request.description().trim());
        tx.setStatus(TransactionStatus.SUCCESS);
        tx.setIdempotencyKey(idempotencyKey);
        tx.setSenderBalanceBefore(senderBefore);
        tx.setSenderBalanceAfter(senderAfter);
        tx.setRecipientBalanceBefore(recipientBefore);
        tx.setRecipientBalanceAfter(recipientAfter);

        DemoTransaction savedTx = transactionRepository.save(tx);
        auditLog.info(
                "[TRANSACTION] ref={} senderId={} recipientId={} amount={} status={} duplicate=false",
                savedTx.getReferenceId(),
                sender.getId(),
                recipient.getId(),
                MoneyFormatter.format(amount),
                savedTx.getStatus()
        );

        return new LedgerTransferResult(toTransferResponse(savedTx), false);
    }

    public static TransferResponse toTransferResponse(DemoTransaction tx) {
        return new TransferResponse(
                tx.getReferenceId(),
                new TransferResponse.PartyBalance(
                        tx.getSender().getHandle(),
                        MoneyFormatter.format(tx.getSenderBalanceAfter())
                ),
                new TransferResponse.PartyBalance(
                        tx.getRecipient().getHandle(),
                        MoneyFormatter.format(tx.getRecipientBalanceAfter())
                ),
                MoneyFormatter.format(tx.getAmount()),
                tx.getDescription(),
                tx.getCreatedAt(),
                tx.getStatus().name(),
                SANDBOX_DISCLAIMER
        );
    }

    private String generateReferenceId() {
        String datePart = REF_DATE_FORMAT.format(Instant.now());
        int randomHex = RANDOM.nextInt(0x1000000);
        return String.format("SIM-%s-%06X", datePart, randomHex);
    }
}
