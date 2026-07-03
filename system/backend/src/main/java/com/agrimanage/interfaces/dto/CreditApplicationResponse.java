package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreditApplicationResponse {
        private Long id;
        private Long orderId;
        private String orderNo;
        private Long customerId;
        private String customerName;
        private BigDecimal creditAmount;
        private Integer creditDays;
        private String approvedBy;
        private Integer approvalLevel;
        private String status;
        private LocalDateTime createdAt;
    }
