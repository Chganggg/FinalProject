package com.agrimanage.adapter.web;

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
import com.agrimanage.interfaces.rest.BossDashboardApi;
import com.agrimanage.interfaces.service.BossDashboardService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class BossDashboardController implements BossDashboardApi {
    private final BossDashboardService bossDashboardService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<BossDashboardResponse> dashboard() {
        return ApiResult.ok(bossDashboardService.getDashboard());
    }

    @Override
    public ApiResult<SalesTodayResponse> salesToday() {
        return ApiResult.ok(bossDashboardService.getSalesToday());
    }

    @Override
    public ApiResult<PaymentsTodayResponse> paymentsToday() {
        return ApiResult.ok(bossDashboardService.getPaymentsToday());
    }

    @Override
    public ApiResult<NewCreditResponse> newCredit() {
        return ApiResult.ok(bossDashboardService.getNewCredit());
    }

    @Override
    public ApiResult<InventoryCapitalResponse> inventoryCapital() {
        return ApiResult.ok(bossDashboardService.getInventoryCapital());
    }

    @Override
    public ApiResult<CreditRatioResponse> creditRatio() {
        return ApiResult.ok(bossDashboardService.getCreditRatio());
    }

    @Override
    public ApiResult<List<SalesmanRankingResponse>> salesmanRanking() {
        return ApiResult.ok(bossDashboardService.getSalesmanRanking());
    }

    @Override
    public ApiResult<OverdueRiskResponse> overdueRisk() {
        return ApiResult.ok(bossDashboardService.getOverdueRisk());
    }

    @Override
    public ApiResult<BadDebtRateResponse> badDebtRate() {
        return ApiResult.ok(bossDashboardService.getBadDebtRate());
    }

    @Override
    public ApiResult<List<RegionDrilldownResponse>> regionDrilldown() {
        return ApiResult.ok(bossDashboardService.getRegionDrilldown());
    }

    @Override
    public ApiResult<PesticideComplianceResponse> pesticideCompliance() {
        return ApiResult.ok(bossDashboardService.getPesticideCompliance());
    }
}
