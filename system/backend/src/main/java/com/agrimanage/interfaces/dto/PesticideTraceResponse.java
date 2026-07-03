package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PesticideTraceResponse {
        private Long id;
        private String batchNo;
        private Long productId;
        private String productName;
        private LocalDate saleDate;
        private Long customerId;
        private String customerName;
        private String idNumber;
        private String cooperativeCode;
        private String purchasePurpose;
        private BigDecimal quantity;
        private String salesPerson;
        private String toxicityLevel;
        private String signature;
        private Boolean archived;
        private LocalDateTime createdAt;
    }
