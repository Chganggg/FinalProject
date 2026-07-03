package com.agrimanage.interfaces.dto;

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
public class CreateSalesOrderRequest {
        @NotNull(message = "客户ID不能为空")
        private Long customerId;

        @NotEmpty(message = "订单明细不能为空")
        private List<SalesOrderItemRequest> items;

        private String paymentMethod;
        private Boolean isCredit;
    }
