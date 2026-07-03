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
@Table(name = "inventory_quality_records")
public class InventoryQualityRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "inspector", length = 50)
    private String inspector;

    @Column(name = "inspection_type", length = 50)
    private String inspectionType;

    @Column(name = "result", length = 20)
    private String result;

    @Column(name = "moisture_content", precision = 10, scale = 2)
    private BigDecimal moistureContent;

    @Column(name = "toxicity_check", length = 50)
    private String toxicityCheck;

    @Column(name = "pass_status")
    private Boolean passStatus;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
