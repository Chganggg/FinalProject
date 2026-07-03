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
@Table(name = "pesticide_trace_records")
public class PesticideTraceRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_no", length = 50)
    private String batchNo;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "sale_date")
    private LocalDate saleDate;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", length = 200)
    private String customerName;

    @Column(name = "id_number", length = 50)
    private String idNumber;

    @Column(name = "cooperative_code", length = 50)
    private String cooperativeCode;

    @Column(name = "purchase_purpose", length = 500)
    private String purchasePurpose;

    @Column(name = "quantity", precision = 18, scale = 2)
    private BigDecimal quantity;

    @Column(name = "sales_person", length = 50)
    private String salesPerson;

    @Column(name = "toxicity_level", length = 20)
    private String toxicityLevel;

    @Column(name = "signature", length = 100)
    private String signature;

    @Column(name = "archived")
    private Boolean archived = false;

    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
