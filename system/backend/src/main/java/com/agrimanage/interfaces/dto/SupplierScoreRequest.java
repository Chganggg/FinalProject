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
public class SupplierScoreRequest {
        private Integer score;
        private Integer deliveryScore;
        private Integer qualityScore;
        private Integer priceScore;
        private Integer serviceScore;
        private String comment;
    }
