package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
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
public class SupplierResponse {
        private Long id;
        private String name;
        private String contactPerson;
        private String phone;
        private String address;
        private String supplierType;
        private String bankAccount;
        private String bankName;
        private String taxId;
        private Boolean isActive;
        private List<QualificationResponse> qualifications;
        private LocalDateTime createdAt;
    }
