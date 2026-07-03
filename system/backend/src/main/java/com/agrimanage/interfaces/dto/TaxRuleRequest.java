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
public class TaxRuleRequest {
        private BigDecimal taxRate;
        private String taxCode;
        private LocalDate effectiveFrom;
        private LocalDate effectiveTo;
    }
