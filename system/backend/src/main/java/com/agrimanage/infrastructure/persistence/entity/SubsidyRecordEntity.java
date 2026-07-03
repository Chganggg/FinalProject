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
@Table(name = "subsidy_records")
public class SubsidyRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "record_no", length = 50)
    private String recordNo;

    @Column(name = "batch_no", length = 50)
    private String batchNo;

    @Column(name = "invoice_no", length = 50)
    private String invoiceNo;

    @Column(name = "order_no", length = 50)
    private String orderNo;

    @Column(name = "policy_no", length = 50)
    private String policyNo;

    @Column(precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(length = 20)
    private String status;

    @Column(name = "first_sign_by", length = 50)
    private String firstSignBy;

    @Column(name = "second_sign_by", length = 50)
    private String secondSignBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
