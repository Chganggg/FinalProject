package com.agrimanage.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "purchase_emergency_events")
public class PurchaseEmergencyEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_no", length = 50)
    private String eventNo;

    @Column(name = "order_id")
    private Long orderId;

    @Column(length = 500)
    private String reason;

    @Column(name = "is_risk_batch")
    private Boolean isRiskBatch = false;

    @Column(name = "alternative_supplier_id")
    private Long alternativeSupplierId;

    @Column(length = 20)
    private String status;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
