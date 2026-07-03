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
public class InvoiceRequest {
        @NotBlank(message = "发票号不能为空")
        private String invoiceNo;

        private Long orderId;
        private Long supplierId;

        @NotBlank(message = "发票类型不能为空")
        private String invoiceType;

        @Positive(message = "金额必须大于0")
        private BigDecimal amount;

        @Positive(message = "税额必须大于0")
        private BigDecimal taxAmount;

        private LocalDate issueDate;
    }
