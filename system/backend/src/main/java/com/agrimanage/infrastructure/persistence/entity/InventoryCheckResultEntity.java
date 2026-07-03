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
@Table(name = "inventory_check_results")
public class InventoryCheckResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id")
    private Long taskId;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "book_quantity", precision = 18, scale = 2)
    private BigDecimal bookQuantity;

    @Column(name = "actual_quantity", precision = 18, scale = 2)
    private BigDecimal actualQuantity;

    @Column(name = "difference", precision = 18, scale = 2)
    private BigDecimal difference;

    @Column(name = "difference_reason", length = 500)
    private String differenceReason;

    @Column(name = "status", length = 20)
    private String status;
}
