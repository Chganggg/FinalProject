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
@Table(name = "cost_adjustments")
public class CostAdjustmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "adjustment_no", length = 50)
    private String adjustmentNo;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "original_cost", precision = 18, scale = 2)
    private BigDecimal originalCost;

    @Column(name = "adjusted_cost", precision = 18, scale = 2)
    private BigDecimal adjustedCost;

    @Column(precision = 18, scale = 2)
    private BigDecimal difference;

    @Column(name = "difference_percent", precision = 10, scale = 4)
    private BigDecimal differencePercent;

    @Column(length = 500)
    private String reason;

    @Column(name = "approved_by", length = 50)
    private String approvedBy;

    @Column(length = 20)
    private String status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
