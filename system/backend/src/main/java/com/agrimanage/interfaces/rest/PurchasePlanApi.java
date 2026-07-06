package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchasePlanRequest;
import com.agrimanage.interfaces.dto.PurchasePlanResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/purchase/plans")
public interface PurchasePlanApi {

    @PostMapping
    ApiResult<PurchasePlanResponse> create(@Valid @RequestBody PurchasePlanRequest request);

    @GetMapping
    ApiResult<PageResponse<PurchasePlanResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/{id}")
    ApiResult<PurchasePlanResponse> getById(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/submit")
    ApiResult<Void> submit(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/approve-request")
    ApiResult<Void> approveRequest(@PathVariable @NotNull Long id, @Valid @RequestBody(required = false) Map<String, Object> request);
}
