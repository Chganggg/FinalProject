package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateSystemRuleRequest {
        @NotBlank(message = "规则键不能为空")
        private String ruleKey;

        @NotBlank(message = "规则名称不能为空")
        private String ruleName;

        private String ruleValue;
        private String description;
    }
