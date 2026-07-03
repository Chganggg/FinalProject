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
public class PurchasePlanResponse {
        private Long id;
        private String planNo;
        private String title;
        private String seasonType;
        private Integer planYear;
        private LocalDate farmingStartDate;
        private LocalDate planStartDate;
        private LocalDate approvalDeadline;
        private BigDecimal totalAmount;
        private String status;
        private String createdBy;
        private List<PlanItemResponse> items;
        private LocalDateTime createdAt;
    }
