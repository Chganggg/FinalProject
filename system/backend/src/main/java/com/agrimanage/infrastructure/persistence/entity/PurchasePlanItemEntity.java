package com.agrimanage.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "purchase_plan_items")
public class PurchasePlanItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id")
    private Long planId;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "planned_quantity", precision = 18, scale = 2)
    private BigDecimal plannedQuantity;

    @Column(name = "estimated_unit_price", precision = 18, scale = 2)
    private BigDecimal estimatedUnitPrice;

    @Column(name = "estimated_total", precision = 18, scale = 2)
    private BigDecimal estimatedTotal;
}
