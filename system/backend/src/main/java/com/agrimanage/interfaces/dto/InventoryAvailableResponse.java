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
public class InventoryAvailableResponse {
        private Long batchId;
        private String batchNo;
        private Long productId;
        private String productName;
        private BigDecimal quantity;
        private BigDecimal availableQuantity;
        private BigDecimal lockedQuantity;
        private String locationCode;
        private LocalDate expiryDate;
        private String status;
    }
