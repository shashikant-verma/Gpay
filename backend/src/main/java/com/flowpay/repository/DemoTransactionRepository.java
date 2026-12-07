package com.flowpay.repository;

import com.flowpay.entity.DemoTransaction;
import com.flowpay.entity.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DemoTransactionRepository extends JpaRepository<DemoTransaction, Long> {

    @Query("SELECT t FROM DemoTransaction t JOIN FETCH t.sender JOIN FETCH t.recipient WHERE t.referenceId = :referenceId")
    Optional<DemoTransaction> findByReferenceIdWithUsers(@Param("referenceId") String referenceId);

    @Query("SELECT t FROM DemoTransaction t JOIN FETCH t.sender JOIN FETCH t.recipient " +
           "WHERE t.sender.id = :senderId AND t.idempotencyKey = :idempotencyKey")
    Optional<DemoTransaction> findBySenderIdAndIdempotencyKey(
        @Param("senderId") Long senderId,
        @Param("idempotencyKey") String idempotencyKey
    );

    @Query(
        value = "SELECT t FROM DemoTransaction t JOIN FETCH t.sender JOIN FETCH t.recipient " +
                "WHERE (t.sender.id = :userId OR t.recipient.id = :userId) " +
                "AND (:status IS NULL OR t.status = :status) " +
                "ORDER BY t.createdAt DESC",
        countQuery = "SELECT COUNT(t) FROM DemoTransaction t " +
                     "WHERE (t.sender.id = :userId OR t.recipient.id = :userId) " +
                     "AND (:status IS NULL OR t.status = :status)"
    )
    Page<DemoTransaction> findHistoryForUser(
        @Param("userId") Long userId,
        @Param("status") TransactionStatus status,
        Pageable pageable
    );
}
