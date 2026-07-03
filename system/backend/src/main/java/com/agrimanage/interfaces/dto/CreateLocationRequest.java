package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateLocationRequest {
        @NotBlank(message = "库位编码不能为空")
        private String locationCode;

        private String locationType;
        private String allowedToxicityLevel;
        private BigDecimal capacity;
    }
