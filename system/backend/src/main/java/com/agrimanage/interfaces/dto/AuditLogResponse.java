package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {
        private Long id;
        private String username;
        private String action;
        private String businessType;
        private String businessId;
        private String detail;
        private String ipAddress;
        private LocalDateTime createdAt;
    }
