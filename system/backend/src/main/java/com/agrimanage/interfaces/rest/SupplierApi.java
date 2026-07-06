package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateSupplierRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.QualificationRequest;
import com.agrimanage.interfaces.dto.QualificationResponse;
import com.agrimanage.interfaces.dto.SupplierPriceResponse;
import com.agrimanage.interfaces.dto.SupplierResponse;
import com.agrimanage.interfaces.dto.SupplierScoreRequest;
import com.agrimanage.interfaces.dto.UpdateSupplierRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/suppliers")
public interface SupplierApi {

    @GetMapping
    ApiResult<PageResponse<SupplierResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping
    ApiResult<SupplierResponse> create(@Valid @RequestBody CreateSupplierRequest request);

    @PutMapping("/{id}")
    ApiResult<SupplierResponse> update(@PathVariable @NotNull Long id, @Valid @RequestBody UpdateSupplierRequest request);

    @GetMapping("/{id}")
    ApiResult<SupplierResponse> getById(@PathVariable @NotNull Long id);

    @GetMapping("/{id}/qualifications")
    ApiResult<List<QualificationResponse>> getQualifications(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/qualifications")
    ApiResult<Void> addQualification(@PathVariable @NotNull Long id, @Valid @RequestBody QualificationRequest request);

    @PostMapping("/{id}/score")
    ApiResult<Void> score(@PathVariable @NotNull Long id, @Valid @RequestBody SupplierScoreRequest request);

    @GetMapping("/{id}/price-history")
    ApiResult<List<SupplierPriceResponse>> getPriceHistory(@PathVariable @NotNull Long id);
}
