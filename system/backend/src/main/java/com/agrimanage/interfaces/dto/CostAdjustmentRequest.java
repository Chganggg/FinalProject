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
public class CostAdjustmentRequest {
        @NotNull(message = "批次ID不能为空")
        private Long batchId;

        @Positive(message = "调整后成本必须大于0")
        private BigDecimal adjustedCost;

        @NotBlank(message = "调整原因不能为空")
        private String reason;
    }
