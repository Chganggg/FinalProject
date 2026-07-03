package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.RebateCalculationResponse;
import com.agrimanage.interfaces.dto.RebateResponse;
import com.agrimanage.interfaces.dto.RebateSettlementResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/finance/rebates")
public interface RebateApi {

    @PostMapping("/calculate")
    ApiResult<RebateCalculationResponse> calculate(@Valid @RequestBody Object request);

    @PostMapping("/settle")
    ApiResult<RebateSettlementResponse> settle(@Valid @RequestBody Object request);

    @GetMapping
    ApiResult<PageResponse<RebateResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);
}
