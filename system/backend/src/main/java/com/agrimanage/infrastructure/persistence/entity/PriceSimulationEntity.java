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
@Table(name = "price_simulations")
public class PriceSimulationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "base_price", precision = 18, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "customer_discount", precision = 10, scale = 4)
    private BigDecimal customerDiscount;

    @Column(name = "quantity_discount", precision = 10, scale = 4)
    private BigDecimal quantityDiscount;

    @Column(name = "payment_discount", precision = 10, scale = 4)
    private BigDecimal paymentDiscount;

    @Column(name = "region_discount", precision = 10, scale = 4)
    private BigDecimal regionDiscount;

    @Column(name = "promotion_discount", precision = 10, scale = 4)
    private BigDecimal promotionDiscount;

    @Column(name = "final_price", precision = 18, scale = 2)
    private BigDecimal finalPrice;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
