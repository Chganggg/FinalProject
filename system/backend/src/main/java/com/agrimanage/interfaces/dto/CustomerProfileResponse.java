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
public class CustomerProfileResponse {
        private Long id;
        private String name;
        private String contactPerson;
        private String phone;
        private String address;
        private String customerType;
        private CreditProfileResponse credit;
        private List<PurchaseHistoryResponse> recentPurchases;
        private List<CustomerPriceResponse> recentPrices;
    }
