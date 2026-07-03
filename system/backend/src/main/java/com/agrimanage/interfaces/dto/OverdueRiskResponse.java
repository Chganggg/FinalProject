package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OverdueRiskResponse {
        private Integer overdueCount;
        private BigDecimal overdueAmount;
        private BigDecimal badDebtRate;
        private List<String> topOverdueCustomers;
    }
