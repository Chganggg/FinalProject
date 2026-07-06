package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateCustomerRequest;
import com.agrimanage.interfaces.dto.CreditProfileRequest;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.CustomerResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.UpdateCustomerRequest;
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

@RequestMapping("/api/customers")
public interface CustomerApi {

    @GetMapping
    ApiResult<PageResponse<CustomerResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping
    ApiResult<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request);

    @PutMapping("/{id}")
    ApiResult<CustomerResponse> update(@PathVariable @NotNull Long id, @Valid @RequestBody UpdateCustomerRequest request);

    @GetMapping("/{id}")
    ApiResult<CustomerResponse> getById(@PathVariable @NotNull Long id);

    @GetMapping("/{id}/credit")
    ApiResult<CreditProfileResponse> getCredit(@PathVariable @NotNull Long id);

    @GetMapping("/{id}/purchase-history")
    ApiResult<List<PurchaseHistoryResponse>> getPurchaseHistory(@PathVariable @NotNull Long id);

    @GetMapping("/{id}/price-history")
    ApiResult<List<CustomerPriceResponse>> getPriceHistory(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/credit-profile")
    ApiResult<Void> updateCreditProfile(@PathVariable @NotNull Long id, @Valid @RequestBody CreditProfileRequest request);
}
