package com.agrimanage.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "customer_credit_profiles")
public class CustomerCreditProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "credit_limit", precision = 18, scale = 2)
    private BigDecimal creditLimit;

    @Column(name = "available_credit", precision = 18, scale = 2)
    private BigDecimal availableCredit;

    @Column(name = "used_credit", precision = 18, scale = 2)
    private BigDecimal usedCredit;

    @Column(name = "credit_days")
    private Integer creditDays = 60;

    @Column(name = "status", length = 20)
    private String status = "NORMAL";

    @Column(name = "warning_threshold")
    private Integer warningThreshold = 80;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
