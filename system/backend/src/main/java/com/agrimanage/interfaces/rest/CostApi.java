package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CostAdjustmentRequest;
import com.agrimanage.interfaces.dto.CostAdjustmentResponse;
import com.agrimanage.interfaces.dto.CostDifferenceResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/finance/cost")
public interface CostApi {

    @PostMapping("/adjust")
    ApiResult<CostAdjustmentResponse> adjust(@Valid @RequestBody CostAdjustmentRequest request);

    @GetMapping("/differences")
    ApiResult<List<CostDifferenceResponse>> listDifferences();
}
