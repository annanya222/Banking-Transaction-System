package com.banking.system.repository;

import com.banking.system.entity.FailedTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {

     List<FailedTransaction> findByTransactionId(String transactionId);

     List<FailedTransaction> findByErrorCategory(String errorCategory);

     List<FailedTransaction> findByOutcome(String outcome);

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
