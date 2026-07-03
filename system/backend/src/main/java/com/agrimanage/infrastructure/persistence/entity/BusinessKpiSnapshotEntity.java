package com.agrimanage.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "business_kpi_snapshots")
public class BusinessKpiSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "snapshot_date")
    private LocalDate snapshotDate;

    @Column(name = "sales_person", length = 50)
    private String salesPerson;

    @Column(name = "sales_amount", precision = 18, scale = 2)
    private BigDecimal salesAmount;

    @Column(name = "payment_amount", precision = 18, scale = 2)
    private BigDecimal paymentAmount;

    @Column(name = "credit_amount", precision = 18, scale = 2)
    private BigDecimal creditAmount;

    @Column(length = 100)
    private String region;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
