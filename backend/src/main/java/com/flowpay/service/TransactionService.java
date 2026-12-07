package com.flowpay.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowpay.dto.TransactionDetailResponse;
import com.flowpay.dto.TransactionHistoryResponse;
import com.flowpay.dto.TransactionItemResponse;
import com.flowpay.dto.TransferRequest;
import com.flowpay.dto.TransferResponse;
import com.flowpay.entity.DemoTransaction;
import com.flowpay.entity.IdempotencyKey;
import com.flowpay.entity.TransactionStatus;
import com.flowpay.entity.User;
import com.flowpay.exception.InvalidTransferException;
import com.flowpay.exception.TransactionNotFoundException;
import com.flowpay.exception.UserNotFoundException;
import com.flowpay.repository.DemoTransactionRepository;
import com.flowpay.repository.IdempotencyKeyRepository;
import com.flowpay.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);
    private static final Duration IDEMPOTENCY_TTL = Duration.ofHours(24);

    public record TransferExecutionResult(TransferResponse response, boolean cached) {
    }

    private final UserRepository userRepository;
    private final DemoTransactionRepository transactionRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final TransferLedgerService transferLedgerService;
    private final AsyncNotificationService asyncNotificationService;
    private final ObjectMapper objectMapper;

    public TransactionService(
            UserRepository userRepository,
            DemoTransactionRepository transactionRepository,
            IdempotencyKeyRepository idempotencyKeyRepository,
            TransferLedgerService transferLedgerService,
            AsyncNotificationService asyncNotificationService,
            ObjectMapper objectMapper
    ) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.transferLedgerService = transferLedgerService;
        this.asyncNotificationService = asyncNotificationService;
        this.objectMapper = objectMapper;
    }

    public TransferExecutionResult transferFunds(Long senderId, TransferRequest request, String idempotencyKey) {
        String trimmedKey = StringUtils.hasText(idempotencyKey) ? idempotencyKey.trim() : null;
        if (trimmedKey != null && trimmedKey.length() > 255) {
            throw new InvalidTransferException("Idempotency-Key must not exceed 255 characters.");
        }

        if (trimmedKey != null) {
            Optional<IdempotencyKey> existing =
                    idempotencyKeyRepository.findBySenderIdAndIdempotencyKey(senderId, trimmedKey);
            if (existing.isPresent()) {
                IdempotencyKey record = existing.get();
                if (record.getExpiresAt().isAfter(Instant.now())) {
                    TransferResponse cachedResponse = deserializeTransferResponse(record.getResponseBody());
                    return new TransferExecutionResult(cachedResponse, true);
                }
                idempotencyKeyRepository.delete(record);
            }
        }

        String normalizedRecipientHandle = UserService.normalizeHandle(request.recipientHandle());
        User recipient = userRepository.findByHandleIgnoreCase(normalizedRecipientHandle)
                .orElseThrow(() -> new UserNotFoundException(
                        "RECIPIENT_NOT_FOUND",
                        "No user found with handle '@" + normalizedRecipientHandle + "'."
                ));

        TransferLedgerService.LedgerTransferResult ledgerResult = executeWithRetry(
                senderId,
                recipient.getId(),
                request,
                trimmedKey
        );

        TransferResponse response = ledgerResult.response();
        if (ledgerResult.duplicate()) {
            return new TransferExecutionResult(response, true);
        }

        if (trimmedKey != null) {
            cacheIdempotencyResponse(senderId, trimmedKey, response);
        }

        asyncNotificationService.sendPaymentNotificationAsync(
                response.transactionId(),
                recipient.getId(),
                response.sender().handle(),
                request.amount()
        );

        return new TransferExecutionResult(response, false);
    }

    private TransferLedgerService.LedgerTransferResult executeWithRetry(
            Long senderId,
            Long recipientId,
            TransferRequest request,
            String trimmedKey
    ) {
        int maxAttempts = 4;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (trimmedKey != null && attempt > 1) {
                Optional<TransferResponse> existing = findExistingTransferResponse(senderId, trimmedKey);
                if (existing.isPresent()) {
                    return new TransferLedgerService.LedgerTransferResult(existing.get(), true);
                }
            }
            try {
                return transferLedgerService.executeAtomicTransfer(
                        senderId,
                        recipientId,
                        request,
                        trimmedKey
                );
            } catch (DataIntegrityViolationException ex) {
                if (trimmedKey != null) {
                    Optional<TransferResponse> existing = findExistingTransferResponse(senderId, trimmedKey);
                    if (existing.isPresent()) {
                        return new TransferLedgerService.LedgerTransferResult(existing.get(), true);
                    }
                }
                throw ex;
            } catch (TransientDataAccessException ex) {
                if (attempt == maxAttempts) {
                    if (trimmedKey != null) {
                        Optional<TransferResponse> existing = findExistingTransferResponse(senderId, trimmedKey);
                        if (existing.isPresent()) {
                            return new TransferLedgerService.LedgerTransferResult(existing.get(), true);
                        }
                    }
                    throw ex;
                }
                try {
                    Thread.sleep(25L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw ex;
                }
            }
        }
        throw new IllegalStateException("Unreachable");
    }

    private Optional<TransferResponse> findExistingTransferResponse(Long senderId, String key) {
        Optional<IdempotencyKey> cached = idempotencyKeyRepository.findBySenderIdAndIdempotencyKey(senderId, key);
        if (cached.isPresent() && cached.get().getExpiresAt().isAfter(Instant.now())) {
            return Optional.of(deserializeTransferResponse(cached.get().getResponseBody()));
        }
        return transactionRepository.findBySenderIdAndIdempotencyKey(senderId, key)
                .map(TransferLedgerService::toTransferResponse);
    }

    @Transactional(readOnly = true)
    public TransactionHistoryResponse getTransactionHistory(
            Long userId,
            int limit,
            int offset,
            TransactionStatus status
    ) {
        int clampedLimit = Math.max(10, Math.min(limit, 50));
        int clampedOffset = Math.max(0, offset);

        OffsetPageRequest pageable = new OffsetPageRequest(
                clampedOffset,
                clampedLimit,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<DemoTransaction> page = transactionRepository.findHistoryForUser(userId, status, pageable);

        List<TransactionItemResponse> items = page.getContent().stream()
                .map(tx -> new TransactionItemResponse(
                        tx.getReferenceId(),
                        tx.getSender().getHandle(),
                        tx.getRecipient().getHandle(),
                        MoneyFormatter.format(tx.getAmount()),
                        tx.getSender().getId().equals(userId) ? "SENT" : "RECEIVED",
                        tx.getDescription(),
                        tx.getCreatedAt(),
                        tx.getStatus().name(),
                        tx.getReferenceId()
                ))
                .toList();

        boolean hasMore = (long) clampedOffset + items.size() < page.getTotalElements();
        return new TransactionHistoryResponse(
                items,
                new TransactionHistoryResponse.Pagination(page.getTotalElements(), clampedLimit, clampedOffset, hasMore)
        );
    }

    @Transactional(readOnly = true)
    public TransactionDetailResponse getTransactionByReferenceId(Long requesterId, String referenceId) {
        DemoTransaction tx = transactionRepository.findByReferenceIdWithUsers(referenceId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "No transaction found with reference ID '" + referenceId + "'."
                ));

        boolean isParticipant = tx.getSender().getId().equals(requesterId)
                || tx.getRecipient().getId().equals(requesterId);
        if (!isParticipant) {
            throw new AccessDeniedException("You do not have permission to view this transaction.");
        }

        return new TransactionDetailResponse(
                tx.getReferenceId(),
                tx.getReferenceId(),
                tx.getSender().getHandle(),
                tx.getRecipient().getHandle(),
                MoneyFormatter.format(tx.getAmount()),
                tx.getSender().getId().equals(requesterId) ? "SENT" : "RECEIVED",
                tx.getDescription(),
                tx.getStatus().name(),
                MoneyFormatter.format(tx.getSenderBalanceBefore()),
                MoneyFormatter.format(tx.getSenderBalanceAfter()),
                MoneyFormatter.format(tx.getRecipientBalanceBefore()),
                MoneyFormatter.format(tx.getRecipientBalanceAfter()),
                TransferLedgerService.SANDBOX_DISCLAIMER,
                tx.getCreatedAt()
        );
    }

    private void cacheIdempotencyResponse(Long senderId, String key, TransferResponse response) {
        try {
            IdempotencyKey entry = new IdempotencyKey();
            entry.setSenderId(senderId);
            entry.setIdempotencyKey(key);
            entry.setResponseBody(objectMapper.writeValueAsString(response));
            entry.setResponseStatusCode(201);
            entry.setExpiresAt(Instant.now().plus(IDEMPOTENCY_TTL));
            idempotencyKeyRepository.save(entry);
        } catch (Exception ex) {
            log.warn("Failed to persist idempotency key for senderId={}: {}", senderId, ex.getMessage());
        }
    }

    private TransferResponse deserializeTransferResponse(String json) {
        try {
            return objectMapper.readValue(json, TransferResponse.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize cached idempotency response", ex);
        }
    }
}
