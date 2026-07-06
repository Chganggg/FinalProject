package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreditUnlockRequest;
import com.agrimanage.interfaces.dto.DecisionRuleRequest;
import com.agrimanage.interfaces.dto.DecisionRuleResponse;
import com.agrimanage.interfaces.dto.RiskWarningResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/dashboard/boss")
public interface DecisionControlApi {

    @PostMapping("/credit-unlock")
    ApiResult<Void> creditUnlock(@Valid @RequestBody CreditUnlockRequest request);

    @PostMapping("/rules")
    ApiResult<DecisionRuleResponse> updateRules(@Valid @RequestBody DecisionRuleRequest request);

    @GetMapping("/warnings")
    ApiResult<List<RiskWarningResponse>> listWarnings();

    @GetMapping("/export")
    ResponseEntity<byte[]> exportData();
}
