package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.ComplianceCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PesticideTraceRequest;
import com.agrimanage.interfaces.dto.PesticideTraceResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/pesticide-traces")
public interface PesticideTraceApi {

    @PostMapping
    ApiResult<PesticideTraceResponse> create(@Valid @RequestBody PesticideTraceRequest request);

    @GetMapping
    ApiResult<PageResponse<PesticideTraceResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/{id}")
    ApiResult<PesticideTraceResponse> getById(@PathVariable @NotNull Long id);

    @GetMapping("/by-batch/{batchNo}")
    ApiResult<List<PesticideTraceResponse>> listByBatch(@PathVariable @NotNull String batchNo);

    @GetMapping("/by-customer/{customerId}")
    ApiResult<List<PesticideTraceResponse>> listByCustomer(@PathVariable @NotNull Long customerId);

    @GetMapping("/search")
    ApiResult<List<PesticideTraceResponse>> search(@RequestParam String q);

    @PostMapping("/{id}/sign")
    ApiResult<Void> sign(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/archive")
    ApiResult<Void> archive(@PathVariable @NotNull Long id);

    @GetMapping("/compliance-check")
    ApiResult<ComplianceCheckResponse> complianceCheck();

    @GetMapping("/export")
    ApiResult<Void> exportTraces();

    @GetMapping("/audit-report")
    ApiResult<Void> auditReport();
}
