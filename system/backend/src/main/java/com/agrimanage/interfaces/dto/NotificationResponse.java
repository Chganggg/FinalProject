package com.agrimanage.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
        private Long id;
        private String title;
        private String content;
        private String type;
        private Boolean isRead;
        private String businessType;
        private String businessId;
        private LocalDateTime createdAt;
    }
