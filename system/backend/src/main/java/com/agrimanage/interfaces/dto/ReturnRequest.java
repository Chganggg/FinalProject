package com.agrimanage.interfaces.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReturnRequest {
    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    @JsonAlias("reason")
    @NotBlank(message = "退货原因不能为空")
    private String returnReason;

    @JsonAlias("qualityIssue")
    private Boolean isQualityIssue;

    @NotEmpty(message = "退货明细不能为空")
    private List<ReturnItemRequest> items;
}
