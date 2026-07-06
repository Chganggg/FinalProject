package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.DamageRequest;
import com.agrimanage.interfaces.dto.DamageResponse;
import com.agrimanage.interfaces.dto.DisposeRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/damages")
public interface DamageApi {

    @PostMapping
    ApiResult<DamageResponse> create(@Valid @RequestBody DamageRequest request);

    @GetMapping
    ApiResult<PageResponse<DamageResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/{id}")
    ApiResult<DamageResponse> getById(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/dispose")
    ApiResult<Void> dispose(@PathVariable @NotNull Long id, @Valid @RequestBody DisposeRequest request);
}
