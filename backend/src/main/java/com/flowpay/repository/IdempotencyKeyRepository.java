package com.flowpay.repository;

import com.flowpay.entity.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

    Optional<IdempotencyKey> findBySenderIdAndIdempotencyKey(Long senderId, String idempotencyKey);

    long deleteByExpiresAtBefore(Instant now);
}
