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
public class CreditProfileResponse {
        private Long customerId;
        private String customerName;
        private BigDecimal creditLimit;
        private BigDecimal availableCredit;
        private BigDecimal usedCredit;
        private Integer creditDays;
        private String status;
        private Integer warningThreshold;
    }
