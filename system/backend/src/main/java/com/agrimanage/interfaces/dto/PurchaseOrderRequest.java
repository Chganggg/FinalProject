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
public class PurchaseOrderRequest {
        private Long planId;

        @NotNull(message = "供应商ID不能为空")
        private Long supplierId;

        private Long warehouseId;

        @NotEmpty(message = "采购明细不能为空")
        private List<OrderItemRequest> items;

        private String paymentTerms;
    }
