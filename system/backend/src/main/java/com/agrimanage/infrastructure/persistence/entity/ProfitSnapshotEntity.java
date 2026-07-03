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
@Table(name = "profit_snapshots")
public class ProfitSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "snapshot_date")
    private LocalDate snapshotDate;

    @Column(name = "total_revenue", precision = 18, scale = 2)
    private BigDecimal totalRevenue;

    @Column(name = "total_cost", precision = 18, scale = 2)
    private BigDecimal totalCost;

    @Column(name = "gross_profit", precision = 18, scale = 2)
    private BigDecimal grossProfit;

    @Column(name = "with_subsidy_profit", precision = 18, scale = 2)
    private BigDecimal withSubsidyProfit;

    @Column(name = "without_subsidy_profit", precision = 18, scale = 2)
    private BigDecimal withoutSubsidyProfit;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
