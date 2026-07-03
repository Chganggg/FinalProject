package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyEventResponse {
        private Long id;
        private String eventNo;
        private Long orderId;
        private String reason;
        private Boolean isRiskBatch;
        private Long alternativeSupplierId;
        private String status;
        private String createdBy;
        private LocalDateTime createdAt;
    }
