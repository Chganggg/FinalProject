package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DecisionRuleResponse {
        private Long id;
        private String ruleName;
        private String ruleType;
        private BigDecimal thresholdValue;
        private String actionType;
        private Boolean isActive;
    }
