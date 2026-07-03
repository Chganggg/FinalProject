package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
        private Long id;
        private String username;
        private String realName;
        private String phone;
        private String email;
        private String department;
        private String region;
        private Boolean enabled;
        private List<String> roles;
        private LocalDateTime createdAt;
    }
