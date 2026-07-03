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
@Table(name = "supplier_scores")
public class SupplierScoreEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "score")
    private Integer score;

    @Column(name = "delivery_score")
    private Integer deliveryScore;

    @Column(name = "quality_score")
    private Integer qualityScore;

    @Column(name = "price_score")
    private Integer priceScore;

    @Column(name = "service_score")
    private Integer serviceScore;

    @Column(name = "evaluation_period", length = 50)
    private String evaluationPeriod;

    @Column(name = "comment", length = 1000)
    private String comment;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
