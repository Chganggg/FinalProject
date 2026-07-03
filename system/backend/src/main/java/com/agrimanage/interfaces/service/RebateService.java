package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.RebateCalculationRequest;
import com.agrimanage.interfaces.dto.RebateCalculationResponse;
import com.agrimanage.interfaces.dto.RebateResponse;
import com.agrimanage.interfaces.dto.RebateSettlementResponse;

public interface RebateService {

    RebateCalculationResponse calculate(RebateCalculationRequest req);

    RebateSettlementResponse settle(Long ruleId);

    PageResponse<RebateResponse> list(int page, int size);
}
