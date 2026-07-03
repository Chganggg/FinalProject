package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BadDebtRateResponse;
import com.agrimanage.interfaces.dto.BossDashboardResponse;
import com.agrimanage.interfaces.dto.CreditRatioResponse;
import com.agrimanage.interfaces.dto.InventoryCapitalResponse;
import com.agrimanage.interfaces.dto.NewCreditResponse;
import com.agrimanage.interfaces.dto.OverdueRiskResponse;
import com.agrimanage.interfaces.dto.PaymentsTodayResponse;
import com.agrimanage.interfaces.dto.PesticideComplianceResponse;
import com.agrimanage.interfaces.dto.RegionDrilldownResponse;
import com.agrimanage.interfaces.dto.SalesTodayResponse;
import com.agrimanage.interfaces.dto.SalesmanRankingResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/dashboard/boss")
public interface BossDashboardApi {

    @GetMapping
    ApiResult<BossDashboardResponse> dashboard();

    @GetMapping("/sales-today")
    ApiResult<SalesTodayResponse> salesToday();

    @GetMapping("/payments-today")
    ApiResult<PaymentsTodayResponse> paymentsToday();

    @GetMapping("/new-credit")
    ApiResult<NewCreditResponse> newCredit();

    @GetMapping("/inventory-capital")
    ApiResult<InventoryCapitalResponse> inventoryCapital();

    @GetMapping("/credit-ratio")
    ApiResult<CreditRatioResponse> creditRatio();

    @GetMapping("/salesman-ranking")
    ApiResult<List<SalesmanRankingResponse>> salesmanRanking();

    @GetMapping("/overdue-risk")
    ApiResult<OverdueRiskResponse> overdueRisk();

    @GetMapping("/bad-debt-rate")
    ApiResult<BadDebtRateResponse> badDebtRate();

    @GetMapping("/region-drilldown")
    ApiResult<List<RegionDrilldownResponse>> regionDrilldown();

    @GetMapping("/pesticide-compliance")
    ApiResult<PesticideComplianceResponse> pesticideCompliance();
}
