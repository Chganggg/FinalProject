package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriceConflictResponse {
        private Long id;
        private Long simulationId;
        private Long rule1Id;
        private Long rule2Id;
        private String conflictDescription;
        private String status;
        private LocalDateTime createdAt;
    }
