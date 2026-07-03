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
@Table(name = "dashboard_snapshots")
public class DashboardSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "snapshot_time")
    private LocalDateTime snapshotTime;

    @Column(name = "daily_sales", precision = 18, scale = 2)
    private BigDecimal dailySales;

    @Column(name = "daily_payments", precision = 18, scale = 2)
    private BigDecimal dailyPayments;

    @Column(name = "daily_new_credit", precision = 18, scale = 2)
    private BigDecimal dailyNewCredit;

    @Column(name = "inventory_capital", precision = 18, scale = 2)
    private BigDecimal inventoryCapital;

    @Column(name = "credit_ratio", precision = 10, scale = 4)
    private BigDecimal creditRatio;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
