package com.banking.system.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "transaction_audit")
@Getter
@Setter
@NoArgsConstructor
public class TransactionAudit {

@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
@Column(name = "audit_id")
private Long auditId;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "transaction_id", nullable = false)
private BankTransaction transaction;

@Column(name = "action", nullable = false, length = 100)
private String action;

@Column(columnDefinition = "TEXT")
private String details;

@CreationTimestamp
@Column(name = "created_at", updatable = false)
private LocalDateTime createdAt;

@Column(name = "thread_name", length = 100)
private String threadName;

@Column(name = "duration_ms")
private Long durationMs;

}
