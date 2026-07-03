package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PesticideComplianceResponse {
        private Integer totalRecords;
        private Integer missingRecords;
        private Boolean compliant;
        private List<String> anomalies;
    }
