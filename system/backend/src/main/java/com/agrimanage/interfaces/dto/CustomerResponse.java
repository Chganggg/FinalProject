package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerResponse {
        private Long id;
        private String name;
        private String contactPerson;
        private String phone;
        private String address;
        private Long regionId;
        private String regionName;
        private String customerType;
        private String idNumber;
        private String businessLicense;
        private LocalDateTime createdAt;
    }
