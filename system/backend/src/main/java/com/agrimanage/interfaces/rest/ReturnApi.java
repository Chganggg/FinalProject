package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PerformanceResponse;
import com.agrimanage.interfaces.dto.ReturnRequest;
import com.agrimanage.interfaces.dto.ReturnResponse;
import com.agrimanage.interfaces.dto.WarehouseCheckRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/sales")
public interface ReturnApi {

    @PostMapping("/returns")
    ApiResult<ReturnResponse> createReturn(@Valid @RequestBody ReturnRequest request);

    @GetMapping("/returns")
    ApiResult<PageResponse<ReturnResponse>> listReturns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping("/returns/{id}/warehouse-check")
    ApiResult<Void> warehouseCheck(@PathVariable @NotNull Long id, @Valid @RequestBody WarehouseCheckRequest request);

    @PostMapping("/returns/{id}/finance-settle")
    ApiResult<Void> financeSettle(@PathVariable @NotNull Long id, @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/performance/recalculate")
    ApiResult<Void> recalculatePerformance();

    @GetMapping("/performance")
    ApiResult<List<PerformanceResponse>> listPerformance();
}
