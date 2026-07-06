package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateSalesOrderRequest;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.CustomerProfileResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.SalesOrderResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/sales")
public interface SalesApi {

    @GetMapping("/customers/search")
    ApiResult<PageResponse<CustomerProfileResponse>> searchCustomers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword);

    @GetMapping("/customers/{id}/profile")
    ApiResult<CustomerProfileResponse> getCustomerProfile(@PathVariable @NotNull Long id);

    @GetMapping("/customers/{id}/credit")
    ApiResult<CreditProfileResponse> getCustomerCredit(@PathVariable @NotNull Long id);

    @GetMapping("/customers/{id}/last-purchases")
    ApiResult<List<PurchaseHistoryResponse>> getCustomerLastPurchases(@PathVariable @NotNull Long id);

    @GetMapping("/customers/{id}/last-prices")
    ApiResult<List<CustomerPriceResponse>> getCustomerLastPrices(@PathVariable @NotNull Long id);

    @PostMapping("/orders")
    ApiResult<SalesOrderResponse> createOrder(@Valid @RequestBody CreateSalesOrderRequest request);

    @GetMapping("/orders")
    ApiResult<PageResponse<SalesOrderResponse>> listOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/orders/{id}")
    ApiResult<SalesOrderResponse> getOrder(@PathVariable @NotNull Long id);

    @PostMapping("/orders/{id}/confirm")
    ApiResult<Void> confirmOrder(@PathVariable @NotNull Long id);

    @PostMapping("/orders/{id}/cancel")
    ApiResult<Void> cancelOrder(@PathVariable @NotNull Long id, @Valid @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/orders/{id}/lock-inventory")
    ApiResult<Void> lockInventory(@PathVariable @NotNull Long id);
}
