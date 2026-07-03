package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SalesTodayResponse {
        private BigDecimal amount;
        private Integer orderCount;
        private BigDecimal compareToYesterday;
    }
