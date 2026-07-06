package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InspectionResponse {
        private Long id;
        private String inspectionNo;
        private Long orderId;
        private String orderNo;
        private Long batchId;
        private String batchNo;
        private String inspector;
        private LocalDate inspectionDate;
        private String result;
        private BigDecimal defectQuantity;
        private String defectDescription;
        private LocalDateTime createdAt;
    }
