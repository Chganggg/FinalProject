package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriceSimulationResponse {
        private Long id;
        private BigDecimal basePrice;
        private BigDecimal customerDiscount;
        private BigDecimal quantityDiscount;
        private BigDecimal paymentDiscount;
        private BigDecimal regionDiscount;
        private BigDecimal promotionDiscount;
        private BigDecimal finalPrice;
        private List<String> warnings;
    }
