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
@Table(name = "purchase_quote_records")
public class PurchaseQuoteRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "quoted_price", precision = 18, scale = 2)
    private BigDecimal quotedPrice;

    @Column(name = "historical_avg_price", precision = 18, scale = 2)
    private BigDecimal historicalAvgPrice;

    @Column(name = "price_diff_percent", precision = 10, scale = 2)
    private BigDecimal priceDiffPercent;

    @Column(name = "is_lowest")
    private Boolean isLowest = false;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
