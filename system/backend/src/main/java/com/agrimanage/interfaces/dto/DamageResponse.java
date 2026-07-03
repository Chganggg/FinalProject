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
public class DamageResponse {
        private Long id;
        private String recordNo;
        private Long batchId;
        private String batchNo;
        private Long productId;
        private String productName;
        private BigDecimal quantity;
        private String damageReason;
        private String photoUrl;
        private String responsiblePerson;
        private String disposalType;
        private String disposalStatus;
        private LocalDateTime createdAt;
    }
