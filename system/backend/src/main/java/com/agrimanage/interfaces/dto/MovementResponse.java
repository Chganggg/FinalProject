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
public class MovementResponse {
        private Long id;
        private Long batchId;
        private String batchNo;
        private Long productId;
        private String productName;
        private String movementType;
        private BigDecimal quantity;
        private String referenceType;
        private String referenceId;
        private String operator;
        private LocalDateTime createdAt;
    }
