package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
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
public class InboundItemRequest {
        private Long productId;

        @NotBlank(message = "批次号不能为空")
        private String batchNo;

        @NotNull(message = "生产日期不能为空")
        private LocalDate productionDate;

        @NotNull(message = "过期日期不能为空")
        private LocalDate expiryDate;

        @Positive(message = "数量必须大于0")
        private BigDecimal quantity;

        @Positive(message = "单价必须大于0")
        private BigDecimal unitPrice;

        private BigDecimal moistureContent;
        private Long locationId;
        private String toxicityLevel;
    }
