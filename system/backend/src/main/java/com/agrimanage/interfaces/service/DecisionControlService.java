package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CreditUnlockRequest;
import com.agrimanage.interfaces.dto.DecisionRuleRequest;
import com.agrimanage.interfaces.dto.DecisionRuleResponse;
import com.agrimanage.interfaces.dto.RiskWarningResponse;
import java.util.List;

public interface DecisionControlService {

    void creditUnlock(CreditUnlockRequest req);

    DecisionRuleResponse createRule(DecisionRuleRequest req);

    List<RiskWarningResponse> getWarnings();

    void exportDashboard();
}
