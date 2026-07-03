package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateWarehouseRequest {
        @NotBlank(message = "仓库名称不能为空")
        private String name;

        @NotBlank(message = "仓库编码不能为空")
        private String code;

        private String address;
        private String manager;
        private String phone;
    }
