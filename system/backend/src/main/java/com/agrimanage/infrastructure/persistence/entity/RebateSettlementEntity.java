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
@Table(name = "rebate_settlements")
public class RebateSettlementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "settlement_no", length = 50)
    private String settlementNo;

    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "rule_id")
    private Long ruleId;

    @Column(name = "calculated_amount", precision = 18, scale = 2)
    private BigDecimal calculatedAmount;

    @Column(name = "offset_ar_amount", precision = 18, scale = 2)
    private BigDecimal offsetArAmount;

    @Column(name = "net_amount", precision = 18, scale = 2)
    private BigDecimal netAmount;

    @Column(length = 20)
    private String status;

    @Column(name = "settled_at")
    private LocalDateTime settledAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
