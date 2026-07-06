package com.agrimanage.adapter.web;

import com.agrimanage.application.service.ReportDownloadService;
import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreditUnlockRequest;
import com.agrimanage.interfaces.dto.DecisionRuleRequest;
import com.agrimanage.interfaces.dto.DecisionRuleResponse;
import com.agrimanage.interfaces.dto.RiskWarningResponse;
import com.agrimanage.interfaces.rest.DecisionControlApi;
import com.agrimanage.interfaces.service.DecisionControlService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DecisionControlController implements DecisionControlApi {
    private final DecisionControlService decisionControlService;
    private final ReportDownloadService reportDownloadService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<Void> creditUnlock(CreditUnlockRequest request) {
        decisionControlService.creditUnlock(request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<DecisionRuleResponse> updateRules(DecisionRuleRequest request) {
        return ApiResult.ok(decisionControlService.createRule(request));
    }

    @Override
    public ApiResult<List<RiskWarningResponse>> listWarnings() {
        return ApiResult.ok(decisionControlService.getWarnings());
    }

    @Override
    public ResponseEntity<byte[]> exportData() {
        decisionControlService.exportDashboard();
        return reportDownloadService.bossDashboard();
    }
}
