package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PriceCalculationRequest;
import com.agrimanage.interfaces.dto.PriceCalculationResponse;
import com.agrimanage.interfaces.dto.PriceConflictResponse;
import com.agrimanage.interfaces.dto.PriceSimulationRequest;
import com.agrimanage.interfaces.dto.PriceSimulationResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/sales/prices")
public interface PricingApi {

    @PostMapping("/calculate")
    ApiResult<PriceCalculationResponse> calculate(@Valid @RequestBody PriceCalculationRequest request);

    @PostMapping("/simulate")
    ApiResult<PriceSimulationResponse> simulate(@Valid @RequestBody PriceSimulationRequest request);

    @GetMapping("/conflicts")
    ApiResult<List<PriceConflictResponse>> listConflicts();
}
