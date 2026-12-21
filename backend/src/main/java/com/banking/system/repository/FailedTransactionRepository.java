package com.banking.system.repository;

import com.banking.system.entity.FailedTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import java.util.List;

public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {

     List<FailedTransaction> findByTransactionId(String transactionId);

     List<FailedTransaction> findByErrorCategory(String errorCategory);

     List<FailedTransaction> findByOutcome(String outcome);

     long countByOutcome(String outcome);

     long countByOutcomeAndFailedAtGreaterThanEqual(String outcome, LocalDateTime failedAt);

     long countByFailedAtGreaterThanEqual(LocalDateTime failedAt);

     @Query(value = """
        SELECT f FROM FailedTransaction f
        WHERE (:search IS NULL OR :search = '' OR
            LOWER(f.transactionId) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(COALESCE(f.sourceAccountId, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(COALESCE(f.destinationAccountId, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(f.errorCategory) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(f.failureReason) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(f.outcome) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:transactionId IS NULL OR :transactionId = '' OR
            LOWER(f.transactionId) LIKE LOWER(CONCAT('%', :transactionId, '%')))
        AND (:accountId IS NULL OR :accountId = '' OR
            LOWER(COALESCE(f.sourceAccountId, '')) LIKE LOWER(CONCAT('%', :accountId, '%')) OR
            LOWER(COALESCE(f.destinationAccountId, '')) LIKE LOWER(CONCAT('%', :accountId, '%')))
        AND (:errorCategory IS NULL OR :errorCategory = '' OR
            LOWER(f.errorCategory) LIKE LOWER(CONCAT('%', :errorCategory, '%')))
        AND (:outcome IS NULL OR :outcome = '' OR UPPER(f.outcome) = UPPER(:outcome))
        AND (:fromDate IS NULL OR f.failedAt >= :fromDate)
        AND (:toDateExclusive IS NULL OR f.failedAt < :toDateExclusive)
        """,
        countQuery = """
        SELECT COUNT(f) FROM FailedTransaction f
        WHERE (:search IS NULL OR :search = '' OR
            LOWER(f.transactionId) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(COALESCE(f.sourceAccountId, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(COALESCE(f.destinationAccountId, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(f.errorCategory) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(f.failureReason) LIKE LOWER(CONCAT('%', :search, '%')) OR
            LOWER(f.outcome) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:transactionId IS NULL OR :transactionId = '' OR
            LOWER(f.transactionId) LIKE LOWER(CONCAT('%', :transactionId, '%')))
        AND (:accountId IS NULL OR :accountId = '' OR
            LOWER(COALESCE(f.sourceAccountId, '')) LIKE LOWER(CONCAT('%', :accountId, '%')) OR
            LOWER(COALESCE(f.destinationAccountId, '')) LIKE LOWER(CONCAT('%', :accountId, '%')))
        AND (:errorCategory IS NULL OR :errorCategory = '' OR
            LOWER(f.errorCategory) LIKE LOWER(CONCAT('%', :errorCategory, '%')))
        AND (:outcome IS NULL OR :outcome = '' OR UPPER(f.outcome) = UPPER(:outcome))
        AND (:fromDate IS NULL OR f.failedAt >= :fromDate)
        AND (:toDateExclusive IS NULL OR f.failedAt < :toDateExclusive)
        """)
     Page<FailedTransaction> findFiltered(
            @Param("search") String search,
            @Param("transactionId") String transactionId,
            @Param("accountId") String accountId,
            @Param("errorCategory") String errorCategory,
            @Param("outcome") String outcome,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive,
            Pageable pageable);

     @Query("""
        SELECT COUNT(f)
        FROM FailedTransaction f
        WHERE f.outcome = 'FAILED'
        AND (
            f.sourceAccountId IN (
                SELECT a.accountId
                FROM Account a
                WHERE a.customer.customerId = :customerId
            )
            OR
            f.destinationAccountId IN (
                SELECT a.accountId
                FROM Account a
                WHERE a.customer.customerId = :customerId
            )
        )
        """)
Long countFailedTransactionsByCustomerId(
        @Param("customerId") Long customerId
);
}
