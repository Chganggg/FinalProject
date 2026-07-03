package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalStatisticsResponse {
        private Long pendingCount;
        private Long approvedCount;
        private Long rejectedCount;
        private Map<String, Long> countByType;
    }
