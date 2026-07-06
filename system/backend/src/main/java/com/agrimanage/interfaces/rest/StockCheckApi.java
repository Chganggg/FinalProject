package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.CheckResultRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.StockCheckRequest;
import com.agrimanage.interfaces.dto.StockCheckResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;

@RequestMapping("/api/stock-checks")
public interface StockCheckApi {

    @PostMapping
    ApiResult<StockCheckResponse> create(@Valid @RequestBody StockCheckRequest request);

    @GetMapping
    ApiResult<PageResponse<StockCheckResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/{id}")
    ApiResult<StockCheckResponse> getById(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/results")
    ApiResult<Void> submitResults(@PathVariable @NotNull Long id, @Valid @RequestBody List<CheckResultRequest> request);

    @PostMapping("/{id}/complete")
    ApiResult<Void> complete(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/diff-approval")
    ApiResult<Void> diffApproval(@PathVariable @NotNull Long id, @Valid @RequestBody ApprovalActionRequest request);
}
