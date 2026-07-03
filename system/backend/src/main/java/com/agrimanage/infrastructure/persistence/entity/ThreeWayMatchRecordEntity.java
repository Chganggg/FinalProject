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
@Table(name = "three_way_match_records")
public class ThreeWayMatchRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "purchase_order_id")
    private Long purchaseOrderId;

    @Column(name = "inbound_id")
    private Long inboundId;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Column(name = "match_status", length = 20)
    private String matchStatus;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
