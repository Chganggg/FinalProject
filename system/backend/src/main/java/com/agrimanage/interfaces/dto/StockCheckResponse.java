package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockCheckResponse {
        private Long id;
        private String taskNo;
        private Long warehouseId;
        private String warehouseName;
        private String status;
        private String createdBy;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;
        private List<CheckResultResponse> results;
        private LocalDateTime createdAt;
    }
