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
@Table(name = "purchase_batches")
public class PurchaseBatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "order_item_id")
    private Long orderItemId;

    @Column(name = "batch_no", length = 50)
    private String batchNo;

    @Column(precision = 18, scale = 2)
    private BigDecimal quantity;

    @Column(name = "received_date")
    private LocalDateTime receivedDate;

    @Column(name = "production_date")
    private LocalDate productionDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "inspection_status", length = 20)
    private String inspectionStatus;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
