package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
public class ReturnResponse {
        private Long id;
        private String returnNo;
        private Long orderId;
        private String orderNo;
        private Long customerId;
        private String customerName;
        private String returnReason;
        private Boolean isQualityIssue;
        private BigDecimal totalQuantity;
        private BigDecimal totalAmount;
        private String warehouseCheckStatus;
        private String financeSettleStatus;
        private String status;
        private LocalDateTime createdAt;
    }
