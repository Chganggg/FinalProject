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
@Table(name = "purchase_inspections")
public class PurchaseInspectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inspection_no", length = 50)
    private String inspectionNo;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(length = 50)
    private String inspector;

    @Column(name = "inspection_date")
    private LocalDateTime inspectionDate;

    @Column(length = 20)
    private String result;

    @Column(name = "defect_quantity", precision = 18, scale = 2)
    private BigDecimal defectQuantity;

    @Column(name = "defect_description", length = 500)
    private String defectDescription;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
