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
public class DecisionRuleRequest {
        @NotBlank(message = "规则名称不能为空")
        private String ruleName;

        @NotBlank(message = "规则类型不能为空")
        private String ruleType;

        private BigDecimal thresholdValue;

        @NotBlank(message = "动作类型不能为空")
        private String actionType;
    }
