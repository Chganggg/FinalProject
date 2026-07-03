package com.agrimanage.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
public class PesticideTraceRequest {
        @NotBlank(message = "批次号不能为空")
        private String batchNo;

        @NotNull(message = "产品ID不能为空")
        private Long productId;

        @NotNull(message = "销售日期不能为空")
        private LocalDate saleDate;

        private Long customerId;

        @NotBlank(message = "客户名称不能为空")
        private String customerName;

        private String idNumber;
        private String cooperativeCode;
        private String purchasePurpose;

        @Positive(message = "数量必须大于0")
        private BigDecimal quantity;

        private String salesPerson;
        private String toxicityLevel;
    }
