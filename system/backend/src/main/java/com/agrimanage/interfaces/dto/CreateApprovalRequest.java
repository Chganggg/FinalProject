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
public class CreateApprovalRequest {
        @NotBlank(message = "业务类型不能为空")
        private String businessType;

        @NotBlank(message = "业务ID不能为空")
        private String businessId;

        @NotBlank(message = "标题不能为空")
        private String title;

        private String description;
        private List<String> approvers;
    }
