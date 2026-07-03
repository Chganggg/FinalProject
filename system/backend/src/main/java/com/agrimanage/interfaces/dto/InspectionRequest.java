package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InspectionRequest {
        @NotNull(message = "采购订单ID不能为空")
        private Long orderId;

        private Long batchId;

        @NotBlank(message = "检验员不能为空")
        private String inspector;

        @NotNull(message = "检验日期不能为空")
        private LocalDate inspectionDate;
    }
