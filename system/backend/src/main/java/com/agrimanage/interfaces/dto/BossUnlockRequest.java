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
public class BossUnlockRequest {
        @NotNull(message = "客户ID不能为空")
        private Long customerId;

        @NotBlank(message = "解锁原因不能为空")
        private String unlockReason;

        @NotBlank(message = "二级授权码不能为空")
        private String secondAuthCode;
    }
