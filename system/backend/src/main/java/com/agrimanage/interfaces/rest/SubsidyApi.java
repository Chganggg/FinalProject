package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BatchSubsidyRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.SubsidyRequest;
import com.agrimanage.interfaces.dto.SubsidyResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/finance/subsidies")
public interface SubsidyApi {

    @PostMapping
    ApiResult<SubsidyResponse> create(@Valid @RequestBody SubsidyRequest request);

    @GetMapping
    ApiResult<PageResponse<SubsidyResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping("/batch-pay")
    ApiResult<Void> batchPay(@Valid @RequestBody BatchSubsidyRequest request);

    @PostMapping("/{id}/second-sign")
    ApiResult<Void> secondSign(@PathVariable @NotNull Long id);
}
