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
@Table(name = "sales_returns")
public class SalesReturnEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "return_no", length = 50)
    private String returnNo;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "return_reason", length = 500)
    private String returnReason;

    @Column(name = "is_quality_issue")
    private Boolean isQualityIssue = false;

    @Column(name = "total_quantity", precision = 18, scale = 2)
    private BigDecimal totalQuantity;

    @Column(name = "total_amount", precision = 18, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "warehouse_check_status", length = 20)
    private String warehouseCheckStatus;

    @Column(name = "finance_settle_status", length = 20)
    private String financeSettleStatus;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
