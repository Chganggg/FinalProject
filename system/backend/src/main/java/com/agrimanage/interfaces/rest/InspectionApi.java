package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.InspectionDecisionRequest;
import com.agrimanage.interfaces.dto.InspectionRequest;
import com.agrimanage.interfaces.dto.InspectionResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/purchase/inspections")
public interface InspectionApi {

    @PostMapping
    ApiResult<InspectionResponse> create(@Valid @RequestBody InspectionRequest request);

    @GetMapping
    ApiResult<PageResponse<InspectionResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping("/{id}/pass")
    ApiResult<Void> pass(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/reject")
    ApiResult<Void> reject(@PathVariable @NotNull Long id, @Valid @RequestBody(required = false) InspectionDecisionRequest request);

    @PostMapping("/{id}/concession-accept")
    ApiResult<Void> concessionAccept(@PathVariable @NotNull Long id, @Valid @RequestBody InspectionDecisionRequest request);
}
