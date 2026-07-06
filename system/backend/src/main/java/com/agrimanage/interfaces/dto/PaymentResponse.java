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
public class PaymentResponse {
        private Long id;
        private String paymentNo;
        private Long receivableId;
        private String receivableNo;
        private Long payableId;
        private String payableNo;
        private Long customerId;
        private String customerName;
        private BigDecimal amount;
        private String paymentMethod;
        private LocalDateTime paymentDate;
        private String confirmedBy;
        private String status;
        private LocalDateTime createdAt;
    }
