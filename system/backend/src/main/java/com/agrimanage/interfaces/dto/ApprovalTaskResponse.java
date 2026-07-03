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
public class ApprovalTaskResponse {
        private Long id;
        private String approver;
        private Integer stepOrder;
        private String status;
        private String comment;
        private LocalDateTime createdAt;
        private LocalDateTime decidedAt;
    }
