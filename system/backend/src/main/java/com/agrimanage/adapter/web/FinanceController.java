package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.FinanceDashboardResponse;
import com.agrimanage.interfaces.dto.InvoiceRequest;
import com.agrimanage.interfaces.dto.InvoiceResponse;
import com.agrimanage.interfaces.dto.LinkPurchaseRequest;
import com.agrimanage.interfaces.dto.ProfitDrilldownResponse;
import com.agrimanage.interfaces.dto.ProfitResponse;
import com.agrimanage.interfaces.dto.ThreeWayMatchRequest;
import com.agrimanage.interfaces.dto.ThreeWayMatchResponse;
import com.agrimanage.interfaces.rest.FinanceApi;
import com.agrimanage.interfaces.service.FinanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class FinanceController implements FinanceApi {
    private final FinanceService financeService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<InvoiceResponse> createInvoice(Object request) {
        return ApiResult.ok(financeService.createInvoice((InvoiceRequest) request));
    }

    @Override
    public ApiResult<Void> certifyInvoice(Long id) {
        financeService.certifyInvoice(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> linkPurchase(Long id, Object request) {
        financeService.linkPurchase(id, (LinkPurchaseRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<ThreeWayMatchResponse> threeWayMatch(Object request) {
        return ApiResult.ok(financeService.match((ThreeWayMatchRequest) request));
    }

    @Override
    public ApiResult<ThreeWayMatchResponse> getThreeWayMatch(Long id) {
        return ApiResult.ok(financeService.getMatch(id));
    }

    @Override
    public ApiResult<ProfitResponse> profit() {
        return ApiResult.ok(financeService.getProfit());
    }

    @Override
    public ApiResult<ProfitDrilldownResponse> profitDrilldown() {
        return ApiResult.ok(financeService.getProfitDrilldown());
    }

    @Override
    public ApiResult<FinanceDashboardResponse> dashboard() {
        return ApiResult.ok(financeService.getDashboard());
    }
}
