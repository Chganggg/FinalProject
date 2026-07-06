package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateSalesOrderRequest;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.CustomerProfileResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.SalesOrderResponse;
import com.agrimanage.interfaces.rest.SalesApi;
import com.agrimanage.interfaces.service.SalesService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SalesController implements SalesApi {
    private final SalesService salesService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<CustomerProfileResponse>> searchCustomers(int page, int size, String keyword) {
        return ApiResult.ok(salesService.searchCustomers(page, size, keyword));
    }

    @Override
    public ApiResult<CustomerProfileResponse> getCustomerProfile(Long id) {
        return ApiResult.ok(salesService.getCustomerProfile(id));
    }

    @Override
    public ApiResult<CreditProfileResponse> getCustomerCredit(Long id) {
        return ApiResult.ok(salesService.getCustomerCredit(id));
    }

    @Override
    public ApiResult<List<PurchaseHistoryResponse>> getCustomerLastPurchases(Long id) {
        return ApiResult.ok(salesService.getLastPurchases(id));
    }

    @Override
    public ApiResult<List<CustomerPriceResponse>> getCustomerLastPrices(Long id) {
        return ApiResult.ok(salesService.getLastPrices(id));
    }

    @Override
    public ApiResult<SalesOrderResponse> createOrder(CreateSalesOrderRequest request) {
        return ApiResult.ok(salesService.createOrder(request));
    }

    @Override
    public ApiResult<PageResponse<SalesOrderResponse>> listOrders(int page, int size) {
        return ApiResult.ok(salesService.listOrders(page, size));
    }

    @Override
    public ApiResult<SalesOrderResponse> getOrder(Long id) {
        return ApiResult.ok(salesService.getOrder(id));
    }

    @Override
    public ApiResult<Void> confirmOrder(Long id) {
        salesService.confirmOrder(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> cancelOrder(Long id, Map<String, Object> request) {
        salesService.cancelOrder(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> lockInventory(Long id) {
        salesService.lockInventory(id);
        return ApiResult.ok(null);
    }
}
