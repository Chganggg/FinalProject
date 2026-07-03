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
public class ReturnItemRequest {
        @NotNull(message = "产品ID不能为空")
        private Long productId;

        @NotNull(message = "批次ID不能为空")
        private Long batchId;

        @Positive(message = "数量必须大于0")
        private BigDecimal quantity;
    }
