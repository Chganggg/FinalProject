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
public class RebateSettlementResponse {
        private Long id;
        private String settlementNo;
        private Long supplierId;
        private Long ruleId;
        private BigDecimal calculatedAmount;
        private BigDecimal offsetArAmount;
        private BigDecimal netAmount;
        private String status;
        private LocalDateTime settledAt;
    }
