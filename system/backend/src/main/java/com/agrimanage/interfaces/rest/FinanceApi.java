package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.FinanceDashboardResponse;
import com.agrimanage.interfaces.dto.InvoiceRequest;
import com.agrimanage.interfaces.dto.InvoiceResponse;
import com.agrimanage.interfaces.dto.LinkPurchaseRequest;
import com.agrimanage.interfaces.dto.ProfitDrilldownResponse;
import com.agrimanage.interfaces.dto.ProfitResponse;
import com.agrimanage.interfaces.dto.ThreeWayMatchRequest;
import com.agrimanage.interfaces.dto.ThreeWayMatchResponse;
import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/finance")
public interface FinanceApi {

    @PostMapping("/invoices")
    ApiResult<InvoiceResponse> createInvoice(@Valid @RequestBody InvoiceRequest request);

    @GetMapping("/invoices")
    ApiResult<List<InvoiceResponse>> listInvoices();

    @PostMapping("/invoices/{id}/certify")
    ApiResult<Void> certifyInvoice(@PathVariable @NotNull Long id);

    @PostMapping("/invoices/{id}/link-purchase")
    ApiResult<Void> linkPurchase(@PathVariable @NotNull Long id, @Valid @RequestBody LinkPurchaseRequest request);

    @PostMapping("/three-way-match")
    ApiResult<ThreeWayMatchResponse> threeWayMatch(@Valid @RequestBody ThreeWayMatchRequest request);

    @GetMapping("/three-way-match/{id}")
    ApiResult<ThreeWayMatchResponse> getThreeWayMatch(@PathVariable @NotNull Long id);

    @GetMapping("/profit")
    ApiResult<ProfitResponse> profit();

    @GetMapping("/profit/drilldown")
    ApiResult<ProfitDrilldownResponse> profitDrilldown();

    @GetMapping("/profit/products")
    ApiResult<List<Map<String, Object>>> productProfit();

    @GetMapping("/dashboard")
    ApiResult<FinanceDashboardResponse> dashboard();
}
