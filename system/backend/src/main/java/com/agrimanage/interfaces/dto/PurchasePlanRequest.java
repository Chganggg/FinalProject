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
public class PurchasePlanRequest {
        @NotBlank(message = "计划标题不能为空")
        private String title;

        private String seasonType;

        @NotNull(message = "计划年份不能为空")
        private Integer planYear;

        private LocalDate farmingStartDate;

        @NotEmpty(message = "计划明细不能为空")
        private List<PlanItemRequest> items;
    }
