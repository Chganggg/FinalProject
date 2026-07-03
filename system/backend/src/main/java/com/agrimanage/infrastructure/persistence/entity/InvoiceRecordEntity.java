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
@Table(name = "invoice_records")
public class InvoiceRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_no", length = 50)
    private String invoiceNo;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "invoice_type", length = 50)
    private String invoiceType;

    @Column(precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "tax_amount", precision = 18, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "issue_date")
    private LocalDate issueDate;

    @Column(name = "certification_date")
    private LocalDate certificationDate;

    @Column(name = "linked_purchase_id")
    private Long linkedPurchaseId;

    @Column(name = "link_date")
    private LocalDate linkDate;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
