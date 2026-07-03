package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CostAdjustmentRequest;
import com.agrimanage.interfaces.dto.CostAdjustmentResponse;
import com.agrimanage.interfaces.dto.CostDifferenceResponse;
import java.util.List;

public interface CostService {

    CostAdjustmentResponse adjust(CostAdjustmentRequest req);

    List<CostDifferenceResponse> getDifferences();
}
