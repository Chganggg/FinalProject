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
public class DamageRequest {
        @NotNull(message = "批次ID不能为空")
        private Long batchId;

        @Positive(message = "数量必须大于0")
        private BigDecimal quantity;

        @NotBlank(message = "报损原因不能为空")
        private String damageReason;

        private String photoUrl;

        @NotBlank(message = "责任人不能为空")
        private String responsiblePerson;
    }
