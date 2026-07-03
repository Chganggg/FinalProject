package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BossDashboardResponse {
        private BigDecimal dailySales;
        private BigDecimal dailyPayments;
        private BigDecimal dailyNewCredit;
        private BigDecimal inventoryCapital;
        private BigDecimal creditRatio;
        private String creditRatioWarning;
        private String inventoryCapitalWarning;
        private List<SalesmanRankingResponse> topSalesmen;
        private Integer overdueOrders;
        private BigDecimal overdueAmount;
        private BigDecimal badDebtRate;
    }
