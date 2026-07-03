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
public class ThreeWayMatchRequest {
        @NotNull(message = "采购订单ID不能为空")
        private Long purchaseOrderId;

        @NotNull(message = "入库单ID不能为空")
        private Long inboundId;

        @NotNull(message = "发票ID不能为空")
        private Long invoiceId;
    }
