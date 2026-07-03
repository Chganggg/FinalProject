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
@Table(name = "sales_performance_records")
public class SalesPerformanceRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sales_person", length = 50)
    private String salesPerson;

    @Column(name = "period", length = 50)
    private String period;

    @Column(name = "order_count")
    private Integer orderCount;

    @Column(name = "total_amount", precision = 18, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "credit_amount", precision = 18, scale = 2)
    private BigDecimal creditAmount;

    @Column(name = "return_amount", precision = 18, scale = 2)
    private BigDecimal returnAmount;

    @Column(name = "commission", precision = 18, scale = 2)
    private BigDecimal commission;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
