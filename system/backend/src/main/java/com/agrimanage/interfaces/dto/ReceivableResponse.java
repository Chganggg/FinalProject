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
public class ReceivableResponse {
        private Long id;
        private Long customerId;
        private String customerName;
        private Long orderId;
        private String orderNo;
        private BigDecimal totalAmount;
        private BigDecimal paidAmount;
        private BigDecimal balance;
        private LocalDate dueDate;
        private Integer agingDays;
        private String status;
        private Boolean freezeCredit;
    }
