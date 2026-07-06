package com.agrimanage.interfaces.service;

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

public interface FinanceService {

    InvoiceResponse createInvoice(InvoiceRequest req);

    List<InvoiceResponse> listInvoices();

    void certifyInvoice(Long id);

    void linkPurchase(Long invoiceId, LinkPurchaseRequest req);

    ThreeWayMatchResponse match(ThreeWayMatchRequest req);

    ThreeWayMatchResponse getMatch(Long id);

    ProfitResponse getProfit();

    ProfitDrilldownResponse getProfitDrilldown();

    List<Map<String, Object>> getProductProfit();

    FinanceDashboardResponse getDashboard();
}
