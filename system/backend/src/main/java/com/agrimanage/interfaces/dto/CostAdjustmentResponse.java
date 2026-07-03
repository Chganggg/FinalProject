package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
public class CostAdjustmentResponse {
        private Long id;
        private String adjustmentNo;
        private Long batchId;
        private Long productId;
        private String productName;
        private BigDecimal originalCost;
        private BigDecimal adjustedCost;
        private BigDecimal difference;
        private BigDecimal differencePercent;
        private String reason;
        private String approvedBy;
        private String status;
        private LocalDateTime createdAt;
    }
