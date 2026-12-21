package com.banking.system.repository;

import com.banking.system.entity.BankTransaction;
import com.banking.system.enums.TransactionType;
import com.banking.system.enums.TransactionStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, String> {
Page<BankTransaction> findBySourceAccount_AccountIdOrDestinationAccount_AccountId(
        String sourceAccountId,
        String destinationAccountId,
        Pageable pageable
);
Page<BankTransaction> findBySourceAccount_Customer_CustomerIdOrDestinationAccount_Customer_CustomerId(
        Long sourceCustomerId,
        Long destinationCustomerId,
        Pageable pageable
);

Page<BankTransaction> findByTransactionType(
        TransactionType transactionType,
        Pageable pageable
);

Page<BankTransaction> findByStatus(
        TransactionStatus status,
        Pageable pageable
);

@Query("""
        SELECT t
        FROM BankTransaction t
        LEFT JOIN t.sourceAccount source
        LEFT JOIN t.destinationAccount destination
        WHERE (:startDate IS NULL OR t.createdAt >= :startDate)
        AND (:endDate IS NULL OR t.createdAt <= :endDate)
        AND (:type IS NULL OR t.transactionType = :type)
        AND (:status IS NULL OR t.status = :status)
        AND (
            :accountId IS NULL
            OR source.accountId = :accountId
            OR destination.accountId = :accountId
        )
        """)
Page<BankTransaction> findByFilters(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("type") TransactionType type,
        @Param("status") TransactionStatus status,
        @Param("accountId") String accountId,
        Pageable pageable
);

@Query("""
        SELECT COUNT(t)
        FROM BankTransaction t
        LEFT JOIN t.sourceAccount source
        LEFT JOIN t.destinationAccount destination
        WHERE t.transactionType = :type
        AND t.status = :status
        AND (
            source.customer.customerId = :customerId
            OR destination.customer.customerId = :customerId
        )
        """)
Long countCustomerTransactionsByTypeAndStatus(
        @Param("customerId") Long customerId,
        @Param("type") TransactionType type,
        @Param("status") TransactionStatus status
);
}
