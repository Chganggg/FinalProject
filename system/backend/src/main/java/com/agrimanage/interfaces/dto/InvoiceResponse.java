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
public class InvoiceResponse {
        private Long id;
        private String invoiceNo;
        private Long orderId;
        private Long supplierId;
        private String supplierName;
        private String invoiceType;
        private BigDecimal amount;
        private BigDecimal taxAmount;
        private LocalDate issueDate;
        private LocalDate certificationDate;
        private Long linkedPurchaseId;
        private LocalDate linkDate;
        private LocalDateTime createdAt;
    }
