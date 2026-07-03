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
@Table(name = "purchase_plans")
public class PurchasePlanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_no", length = 50)
    private String planNo;

    @Column(length = 200)
    private String title;

    @Column(name = "season_type", length = 50)
    private String seasonType;

    @Column(name = "plan_year")
    private Integer planYear;

    @Column(name = "farming_start_date")
    private LocalDate farmingStartDate;

    @Column(name = "plan_start_date")
    private LocalDate planStartDate;

    @Column(name = "approval_deadline")
    private LocalDate approvalDeadline;

    @Column(name = "total_amount", precision = 18, scale = 2)
    private BigDecimal totalAmount;

    @Column(length = 20)
    private String status;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
