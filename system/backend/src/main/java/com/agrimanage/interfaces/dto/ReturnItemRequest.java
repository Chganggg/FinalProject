package com.agrimanage.interfaces.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReturnItemRequest {
    @NotNull(message = "产品ID不能为空")
    private Long productId;

    private Long batchId;

    @Positive(message = "数量必须大于0")
    private BigDecimal quantity;
}
