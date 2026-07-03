package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateProductRequest {
        @NotBlank(message = "产品名称不能为空")
        private String name;

        @NotBlank(message = "产品编码不能为空")
        private String code;

        private String category;
        private String specification;
        private String unit;
        private String toxicityLevel;
        private BigDecimal moistureThreshold;
        private BigDecimal safetyStock;
        private BigDecimal minStock;
        private BigDecimal maxStock;
        private BigDecimal defaultPrice;
        private BigDecimal taxRate;
    }
