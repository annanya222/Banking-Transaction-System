package com.banking.system.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor
public class Customer {

@Id 
@GeneratedValue(strategy = GenerationType.IDENTITY)
@Column(name = "customer_id")
private Long customerId;

@Column(name = "full_name", nullable = false, length = 100)
private String fullName;

@Column(unique = true, length = 150)
private String email;

@Column(unique = true, length = 15)
private String phone;

@CreationTimestamp
@Column(name = "created_at", updatable = false)
private LocalDateTime createdAt;

@Column(name = "is_active", nullable = false)
private Boolean isActive = true;
}