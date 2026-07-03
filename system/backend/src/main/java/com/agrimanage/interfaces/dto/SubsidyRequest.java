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
public class SubsidyRequest {
        @NotBlank(message = "批次号不能为空")
        private String batchNo;

        @NotBlank(message = "发票号不能为空")
        private String invoiceNo;

        @NotBlank(message = "订单号不能为空")
        private String orderNo;

        @NotBlank(message = "政策号不能为空")
        private String policyNo;

        @Positive(message = "金额必须大于0")
        private BigDecimal amount;

        private Long customerId;
    }
