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
@Table(name = "inventory_outbounds")
public class InventoryOutboundEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "outbound_no", length = 50)
    private String outboundNo;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "total_quantity", precision = 18, scale = 2)
    private BigDecimal totalQuantity;

    @Column(name = "operator", length = 50)
    private String operator;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
