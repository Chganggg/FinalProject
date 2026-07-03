package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PaymentRequest;
import com.agrimanage.interfaces.dto.PaymentResponse;
import com.agrimanage.interfaces.rest.PaymentApi;
import com.agrimanage.interfaces.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PaymentController implements PaymentApi {
    private final PaymentService paymentService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PaymentResponse> create(Object request) {
        return ApiResult.ok(paymentService.create((PaymentRequest) request));
    }

    @Override
    public ApiResult<PageResponse<PaymentResponse>> list(int page, int size) {
        return ApiResult.ok(paymentService.list(page, size));
    }

    @Override
    public ApiResult<Void> confirm(Long id) {
        paymentService.confirm(id);
        return ApiResult.ok(null);
    }
}
