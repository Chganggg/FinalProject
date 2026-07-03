package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyEventRequest {
        private Long orderId;

        @NotBlank(message = "紧急原因不能为空")
        private String reason;

        private Boolean isRiskBatch;
        private Long alternativeSupplierId;
    }
