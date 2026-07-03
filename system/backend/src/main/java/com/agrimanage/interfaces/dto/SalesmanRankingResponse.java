package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SalesmanRankingResponse {
        private String salesPerson;
        private BigDecimal salesAmount;
        private BigDecimal paymentAmount;
        private BigDecimal creditAmount;
        private Integer rank;
        private String region;
    }
