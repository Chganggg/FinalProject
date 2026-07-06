package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PaymentRequest;
import com.agrimanage.interfaces.dto.PaymentResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/finance/payments")
public interface PaymentApi {

    @PostMapping
    ApiResult<PaymentResponse> create(@Valid @RequestBody PaymentRequest request);

    @GetMapping
    ApiResult<PageResponse<PaymentResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping("/{id}/confirm")
    ApiResult<Void> confirm(@PathVariable @NotNull Long id);
}
