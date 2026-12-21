package com.banking.system.entity;

import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;


import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_transactions")
@Getter
@Setter
@NoArgsConstructor
public class BankTransaction {
@Id
@Column(name = "transaction_id", length = 64)
private String transactionId;

@Enumerated(EnumType.STRING)
@Column(name = "transaction_type", nullable = false, length = 20)
private TransactionType transactionType;

@Column(name = "requested_amount", nullable = false, precision = 19, scale = 2)
private BigDecimal requestedAmount;

@Column(precision = 19, scale = 2)
private BigDecimal amount;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "source_account_id")
private Account sourceAccount;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "destination_account_id")
private Account destinationAccount;

@Column(name = "requested_source_account", length = 30)
private String requestedSourceAccount;

@Column(name = "requested_destination_account", length = 30)
private String requestedDestinationAccount;

@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 20)
private TransactionStatus status = TransactionStatus.PROCESSING;

@CreationTimestamp
@Column(name = "created_at", updatable = false)
private LocalDateTime createdAt;
}
