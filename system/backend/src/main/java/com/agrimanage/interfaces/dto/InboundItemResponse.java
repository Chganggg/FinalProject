package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InboundItemResponse {
        private Long id;
        private Long productId;
        private String productName;
        private String batchNo;
        private LocalDate productionDate;
        private LocalDate expiryDate;
        private BigDecimal quantity;
        private BigDecimal unitPrice;
        private BigDecimal moistureContent;
        private Long locationId;
        private String locationCode;
        private String toxicityLevel;
    }
