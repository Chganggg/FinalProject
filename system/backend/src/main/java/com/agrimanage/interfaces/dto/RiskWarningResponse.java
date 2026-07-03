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
public class RiskWarningResponse {
        private Long id;
        private String warningType;
        private String businessId;
        private String warningLevel;
        private String warningMessage;
        private Boolean isResolved;
        private LocalDateTime createdAt;
    }
