package com.agrimanage.application;

import com.agrimanage.interfaces.dto.ReturnRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReturnRequestCompatibilityTest {

    @Test
    void frontendReturnPayloadMapsReasonAndQualityIssueFields() throws Exception {
        String json = """
                {
                  "orderId": 1,
                  "reason": "QUALITY",
                  "qualityIssue": true,
                  "warehouseStatus": "ACCEPTED",
                  "remark": "包装破损，客户退回",
                  "items": [
                    {"productId": 1, "quantity": 2, "unitPrice": 120}
                  ]
                }
                """;

        ReturnRequest request = new ObjectMapper().readValue(json, ReturnRequest.class);

        assertThat(request.getReturnReason()).isEqualTo("QUALITY");
        assertThat(request.getIsQualityIssue()).isTrue();
        assertThat(request.getItems()).hasSize(1);
        assertThat(request.getItems().get(0).getBatchId()).isNull();
        assertThat(request.getItems().get(0).getQuantity()).isEqualByComparingTo(new BigDecimal("2"));
    }
}
