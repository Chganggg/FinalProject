package com.agrimanage.interfaces.service;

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

public interface BossDashboardService {

    BossDashboardResponse getDashboard();

    SalesTodayResponse getSalesToday();

    PaymentsTodayResponse getPaymentsToday();

    NewCreditResponse getNewCredit();

    InventoryCapitalResponse getInventoryCapital();

    CreditRatioResponse getCreditRatio();

    List<SalesmanRankingResponse> getSalesmanRanking();

    OverdueRiskResponse getOverdueRisk();

    BadDebtRateResponse getBadDebtRate();

    List<RegionDrilldownResponse> getRegionDrilldown();

    PesticideComplianceResponse getPesticideCompliance();
}
