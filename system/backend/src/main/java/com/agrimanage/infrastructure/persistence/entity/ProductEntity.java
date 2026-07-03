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
@Table(name = "products")
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "code", length = 50, unique = true)
    private String code;

    @Column(name = "category", length = 50)
    private String category;

    @Column(name = "specification", length = 500)
    private String specification;

    @Column(name = "unit", length = 20)
    private String unit;

    @Column(name = "toxicity_level", length = 20)
    private String toxicityLevel;

    @Column(name = "moisture_threshold", precision = 10, scale = 2)
    private BigDecimal moistureThreshold;

    @Column(name = "safety_stock", precision = 18, scale = 2)
    private BigDecimal safetyStock;

    @Column(name = "min_stock", precision = 18, scale = 2)
    private BigDecimal minStock;

    @Column(name = "max_stock", precision = 18, scale = 2)
    private BigDecimal maxStock;

    @Column(name = "default_price", precision = 18, scale = 2)
    private BigDecimal defaultPrice;

    @Column(name = "tax_rate", precision = 10, scale = 4)
    private BigDecimal taxRate;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
