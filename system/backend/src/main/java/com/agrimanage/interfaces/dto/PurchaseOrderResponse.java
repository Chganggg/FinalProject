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
public class PurchaseOrderResponse {
        private Long id;
        private String orderNo;
        private Long planId;
        private String planNo;
        private Long supplierId;
        private String supplierName;
        private Long warehouseId;
        private String warehouseName;
        private BigDecimal totalAmount;
        private String status;
        private String paymentTerms;
        private String createdBy;
        private List<OrderItemResponse> items;
        private LocalDateTime createdAt;
    }
