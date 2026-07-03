package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.PriceCalculationRequest;
import com.agrimanage.interfaces.dto.PriceCalculationResponse;
import com.agrimanage.interfaces.dto.PriceConflictResponse;
import com.agrimanage.interfaces.dto.PriceSimulationRequest;
import com.agrimanage.interfaces.dto.PriceSimulationResponse;
import java.util.List;

public interface PricingService {

    PriceCalculationResponse calculate(PriceCalculationRequest req);

    PriceSimulationResponse simulate(PriceSimulationRequest req);

    List<PriceConflictResponse> getConflicts();
}
