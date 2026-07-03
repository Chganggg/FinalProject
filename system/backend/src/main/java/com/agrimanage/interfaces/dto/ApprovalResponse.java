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
public class ApprovalResponse {
        private Long id;
        private String businessType;
        private String businessId;
        private String title;
        private String description;
        private String requestor;
        private String status;
        private Integer currentStep;
        private Integer totalSteps;
        private List<ApprovalTaskResponse> tasks;
        private LocalDateTime createdAt;
    }
