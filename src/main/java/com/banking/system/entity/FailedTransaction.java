
package com.banking.system.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "failed_transactions")
@Getter
@Setter
@NoArgsConstructor
public class FailedTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "failure_id")
    private Long failureId;

    @Column(name = "transaction_id", nullable = false, length = 64)
    private String transactionId;

    @Column(name = "source_account_id", length = 30)
     private String sourceAccountId;

    @Column(name = "destination_account_id", length = 30)
     private String destinationAccountId;

    @Column(name = "error_category", nullable = false, length = 100)
    private String errorCategory;

    @Column(name = "failure_reason", nullable = false, length = 500)
    private String failureReason;

    @Column(name = "outcome", nullable = false, length = 20)
    private String outcome;

    @CreationTimestamp
    @Column(name = "failed_at", updatable = false)
    private LocalDateTime failedAt;

}
