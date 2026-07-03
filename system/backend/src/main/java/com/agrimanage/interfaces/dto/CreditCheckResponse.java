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
public class CreditCheckResponse {
        private Boolean allowed;
        private String reason;
        private BigDecimal creditLimit;
        private BigDecimal availableCredit;
        private BigDecimal usedCredit;
        private BigDecimal requestAmount;
        private String suggestedLevel;
    }
