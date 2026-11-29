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

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "transaction_id", nullable = false)
private BankTransaction transaction;

@Column(name = "failure_category", nullable = false, length = 50)
private String failureCategory;

@Column(name = "failure_reason", nullable = false, length = 255)
private String failureReason;

@CreationTimestamp
@Column(name = "created_at", updatable = false)
private LocalDateTime createdAt;
}
