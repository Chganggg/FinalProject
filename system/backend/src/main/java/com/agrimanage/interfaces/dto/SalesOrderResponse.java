package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SalesOrderResponse {
        private Long id;
        private String orderNo;
        private Long customerId;
        private String customerName;
        private String salesPerson;
        private BigDecimal totalAmount;
        private BigDecimal discountAmount;
        private BigDecimal finalAmount;
        private String paymentMethod;
        private Boolean isCredit;
        private String status;
        private List<SalesOrderItemResponse> items;
        private LocalDateTime createdAt;
    }
