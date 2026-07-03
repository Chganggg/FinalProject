package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateCustomerRequest;
import com.agrimanage.interfaces.dto.CreditProfileRequest;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.CustomerResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.UpdateCustomerRequest;
import com.agrimanage.interfaces.rest.CustomerApi;
import com.agrimanage.interfaces.service.CustomerService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CustomerController implements CustomerApi {
    private final CustomerService customerService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<CustomerResponse>> list(int page, int size) {
        return ApiResult.ok(customerService.list(page, size));
    }

    @Override
    public ApiResult<CustomerResponse> create(Object request) {
        return ApiResult.ok(customerService.create((CreateCustomerRequest) request));
    }

    @Override
    public ApiResult<CustomerResponse> update(Long id, Object request) {
        return ApiResult.ok(customerService.update(id, (UpdateCustomerRequest) request));
    }

    @Override
    public ApiResult<CustomerResponse> getById(Long id) {
        return ApiResult.ok(customerService.getById(id));
    }

    @Override
    public ApiResult<CreditProfileResponse> getCredit(Long id) {
        return ApiResult.ok(customerService.getCredit(id));
    }

    @Override
    public ApiResult<List<PurchaseHistoryResponse>> getPurchaseHistory(Long id) {
        return ApiResult.ok(customerService.getPurchaseHistory(id));
    }

    @Override
    public ApiResult<List<CustomerPriceResponse>> getPriceHistory(Long id) {
        return ApiResult.ok(customerService.getPriceHistory(id));
    }

    @Override
    public ApiResult<Void> updateCreditProfile(Long id, Object request) {
        customerService.setCreditProfile(id, (CreditProfileRequest) request);
        return ApiResult.ok(null);
    }
}
