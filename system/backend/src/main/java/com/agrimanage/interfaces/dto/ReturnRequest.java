package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReturnRequest {
        @NotNull(message = "订单ID不能为空")
        private Long orderId;

        @NotBlank(message = "退货原因不能为空")
        private String returnReason;

        private Boolean isQualityIssue;

        @NotEmpty(message = "退货明细不能为空")
        private List<ReturnItemRequest> items;
    }
