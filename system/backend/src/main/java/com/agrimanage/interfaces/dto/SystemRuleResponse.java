package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SystemRuleResponse {
        private Long id;
        private String ruleKey;
        private String ruleName;
        private String ruleValue;
        private String description;
        private Boolean enabled;
        private LocalDateTime createdAt;
    }
