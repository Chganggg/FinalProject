package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegionDrilldownResponse {
        private String region;
        private BigDecimal salesAmount;
        private BigDecimal lastWeekAmount;
        private BigDecimal growthRate;
        private Boolean isRed;
    }
