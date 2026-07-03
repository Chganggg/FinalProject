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
public class PurchaseBatchResponse {
        private Long id;
        private Long orderId;
        private Long orderItemId;
        private String batchNo;
        private BigDecimal quantity;
        private LocalDate receivedDate;
        private LocalDate productionDate;
        private LocalDate expiryDate;
        private String inspectionStatus;
    }
