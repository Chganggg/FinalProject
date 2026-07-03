package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
public class SubsidyResponse {
        private Long id;
        private String recordNo;
        private String batchNo;
        private String invoiceNo;
        private String orderNo;
        private String policyNo;
        private BigDecimal amount;
        private Long customerId;
        private String customerName;
        private String status;
        private String firstSignBy;
        private String secondSignBy;
        private LocalDateTime createdAt;
    }
