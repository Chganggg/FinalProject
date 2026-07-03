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
public class LockBatchRequest {
        @Positive(message = "锁定数量必须大于0")
        private BigDecimal quantity;

        @NotBlank(message = "锁定原因不能为空")
        private String lockReason;

        @NotBlank(message = "锁定类型不能为空")
        private String lockType;
    }
