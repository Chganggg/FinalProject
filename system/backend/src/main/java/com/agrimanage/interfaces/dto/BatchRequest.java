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
public class BatchRequest {
        private Long orderItemId;

        @NotBlank(message = "批次号不能为空")
        private String batchNo;

        @Positive(message = "数量必须大于0")
        private BigDecimal quantity;

        private LocalDate productionDate;
        private LocalDate expiryDate;
    }
