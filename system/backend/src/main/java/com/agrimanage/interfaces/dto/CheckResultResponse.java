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
public class CheckResultResponse {
        private Long productId;
        private String productName;
        private Long batchId;
        private String batchNo;
        private BigDecimal bookQuantity;
        private BigDecimal actualQuantity;
        private BigDecimal difference;
        private String differenceReason;
        private String status;
    }
