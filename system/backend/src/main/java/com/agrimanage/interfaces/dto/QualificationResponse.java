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
public class QualificationResponse {
        private Long id;
        private String qualType;
        private String qualNumber;
        private String issuingAuthority;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private String status;
    }
