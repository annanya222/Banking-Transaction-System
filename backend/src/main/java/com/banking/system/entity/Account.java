package com.banking.system.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "accounts")
@Getter
@Setter
@NoArgsConstructor
public class Account {
@Id 
@Column(name = "account_id", length = 30)
private String accountId;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "customer_id", nullable = false)
private Customer customer;

@Column(nullable = false, precision = 19, scale = 2)
private BigDecimal balance = BigDecimal.ZERO;

@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 20)
private AccountStatus status = AccountStatus.ACTIVE;

@Enumerated(EnumType.STRING)
@Column(name = "status_before_customer_deactivation", length = 20)
private AccountStatus statusBeforeCustomerDeactivation;

@CreationTimestamp
@Column(name = "created_at", updatable = false)
private LocalDateTime createdAt;

}

