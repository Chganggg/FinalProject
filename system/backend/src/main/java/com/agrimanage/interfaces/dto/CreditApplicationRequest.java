package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreditApplicationRequest {
        @NotNull(message = "订单ID不能为空")
        private Long orderId;

        @NotNull(message = "客户ID不能为空")
        private Long customerId;

        @Positive(message = "赊销金额必须大于0")
        private BigDecimal creditAmount;

        private Integer creditDays;
    }
