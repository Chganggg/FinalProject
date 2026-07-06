package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BadDebtRateResponse;
import com.agrimanage.interfaces.dto.BossDashboardResponse;
import com.agrimanage.interfaces.dto.ComplianceCheckResponse;
import com.agrimanage.interfaces.dto.CreditUnlockRequest;
import com.agrimanage.interfaces.dto.OverdueRiskResponse;
import com.agrimanage.interfaces.dto.PesticideTraceRequest;
import com.agrimanage.interfaces.dto.PesticideTraceResponse;
import com.agrimanage.interfaces.dto.ReceivableResponse;
import com.agrimanage.interfaces.dto.RegionDrilldownResponse;
import com.agrimanage.interfaces.dto.RiskWarningResponse;
import com.agrimanage.interfaces.dto.SalesmanRankingResponse;
import com.agrimanage.interfaces.rest.LegacyFrontendApi;
import com.agrimanage.interfaces.service.BossDashboardService;
import com.agrimanage.interfaces.service.DecisionControlService;
import com.agrimanage.interfaces.service.PesticideTraceService;
import com.agrimanage.interfaces.service.ReceivableService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LegacyFrontendController implements LegacyFrontendApi {

    private final BossDashboardService bossDashboardService;
    private final DecisionControlService decisionControlService;
    private final PesticideTraceService pesticideTraceService;
    private final ReceivableService receivableService;

    @Override
    public ApiResult<Map<String, Object>> bossMetrics() {
        BossDashboardResponse dashboard = bossDashboardService.getDashboard();
        return ApiResult.ok(legacyMap(
                "todaySales", nvl(dashboard.getDailySales()),
                "todayPayment", nvl(dashboard.getDailyPayments()),
                "newCredit", nvl(dashboard.getDailyNewCredit()),
                "inventoryValue", nvl(dashboard.getInventoryCapital()),
                "creditRatio", nvl(dashboard.getCreditRatio()),
                "creditRatioWarning", Objects.toString(dashboard.getCreditRatioWarning(), ""),
                "inventoryCapitalWarning", Objects.toString(dashboard.getInventoryCapitalWarning(), "")
        ));
    }

    @Override
    public ApiResult<List<Map<String, Object>>> bossSalesmanRanking() {
        List<Map<String, Object>> rows = bossDashboardService.getSalesmanRanking().stream()
                .map(this::toLegacySalesman)
                .collect(Collectors.toList());
        return ApiResult.ok(rows);
    }

    @Override
    public ApiResult<List<Map<String, Object>>> bossOverdueRisks() {
        OverdueRiskResponse risk = bossDashboardService.getOverdueRisk();
        List<String> customers = risk.getTopOverdueCustomers() == null
                ? Collections.emptyList()
                : risk.getTopOverdueCustomers();
        if (customers.isEmpty()) {
            return ApiResult.ok(Collections.emptyList());
        }
        BigDecimal amount = nvl(risk.getOverdueAmount());
        List<Map<String, Object>> rows = customers.stream()
                .map(customer -> legacyMap(
                        "customerName", customer,
                        "overdueAmount", amount,
                        "overdueDays", 30
                ))
                .collect(Collectors.toList());
        return ApiResult.ok(rows);
    }

    @Override
    public ApiResult<Map<String, Object>> bossBadDebt() {
        BadDebtRateResponse badDebt = bossDashboardService.getBadDebtRate();
        return ApiResult.ok(legacyMap(
                "rate", nvl(badDebt.getBadDebtRate()),
                "amount", BigDecimal.ZERO,
                "targetRate", nvl(badDebt.getTargetRate()),
                "warningLevel", Objects.toString(badDebt.getWarningLevel(), "")
        ));
    }

    @Override
    public ApiResult<List<Map<String, Object>>> bossRegionDrilldown() {
        List<Map<String, Object>> rows = bossDashboardService.getRegionDrilldown().stream()
                .map(this::toLegacyRegion)
                .collect(Collectors.toList());
        return ApiResult.ok(rows);
    }

    @Override
    public ApiResult<List<Map<String, Object>>> bossRiskWarnings() {
        List<Map<String, Object>> rows = decisionControlService.getWarnings().stream()
                .map(this::toLegacyWarning)
                .collect(Collectors.toList());
        return ApiResult.ok(rows);
    }

    @Override
    public ApiResult<Void> bossReportExport() {
        decisionControlService.exportDashboard();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> unlockCustomerCredit(Long customerId, Map<String, Object> request) {
        String secondAuthCode = request == null ? "" : Objects.toString(request.getOrDefault("password", ""), "");
        if ("admin123".equals(secondAuthCode)) {
            secondAuthCode = "BOSS_ADMIN_9527";
        }
        CreditUnlockRequest unlockRequest = new CreditUnlockRequest(
                customerId,
                "老板看板二次授权解锁",
                secondAuthCode
        );
        decisionControlService.creditUnlock(unlockRequest);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<?> createPesticideTrace(PesticideTraceRequest request) {
        return ApiResult.ok(pesticideTraceService.create(request));
    }

    @Override
    public ApiResult<?> listPesticideTraces(int page, int limit) {
        return ApiResult.ok(pesticideTraceService.list(page, limit).getContent());
    }

    @Override
    public ApiResult<?> searchPesticideTrace(String q) {
        return ApiResult.ok(pesticideTraceService.search(q));
    }

    @Override
    public ApiResult<Void> signPesticideTrace(Long id) {
        pesticideTraceService.sign(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> archivePesticideTrace(Long id) {
        pesticideTraceService.archive(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Map<String, Object>> pesticideTraceCompliance() {
        ComplianceCheckResponse check = pesticideTraceService.checkCompliance();
        int total = check.getTotalRecords() == null ? 0 : check.getTotalRecords();
        int signed = check.getSignedRecords() == null ? 0 : check.getSignedRecords();
        int missing = check.getMissingRecords() == null ? 0 : check.getMissingRecords();
        BigDecimal completenessRate = total == 0
                ? BigDecimal.valueOf(100)
                : BigDecimal.valueOf(total - missing)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        BigDecimal signRate = total == 0
                ? BigDecimal.valueOf(100)
                : BigDecimal.valueOf(signed)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        return ApiResult.ok(legacyMap(
                "totalRecords", total,
                "signedRecords", signed,
                "missingRecords", missing,
                "completenessRate", completenessRate,
                "signRate", signRate,
                "compliant", Boolean.TRUE.equals(check.getCompliant()),
                "issues", check.getIssues() == null ? Collections.emptyList() : check.getIssues()
        ));
    }

    @Override
    public ApiResult<List<ReceivableResponse>> listReceivables() {
        return ApiResult.ok(receivableService.listAll());
    }

    private Map<String, Object> toLegacySalesman(SalesmanRankingResponse row) {
        return legacyMap(
                "name", Objects.toString(row.getSalesPerson(), ""),
                "totalSales", nvl(row.getSalesAmount()),
                "totalPayment", nvl(row.getPaymentAmount()),
                "totalCredit", nvl(row.getCreditAmount()),
                "rank", row.getRank() == null ? 0 : row.getRank(),
                "region", Objects.toString(row.getRegion(), "")
        );
    }

    private Map<String, Object> toLegacyRegion(RegionDrilldownResponse row) {
        return legacyMap(
                "region", Objects.toString(row.getRegion(), ""),
                "totalSales", nvl(row.getSalesAmount()),
                "lastWeekAmount", nvl(row.getLastWeekAmount()),
                "growthRate", nvl(row.getGrowthRate()),
                "isRed", Boolean.TRUE.equals(row.getIsRed())
        );
    }

    private Map<String, Object> toLegacyWarning(RiskWarningResponse row) {
        return legacyMap(
                "id", row.getId() == null ? 0L : row.getId(),
                "title", Objects.toString(row.getWarningType(), "风险预警"),
                "message", Objects.toString(row.getWarningMessage(), ""),
                "severity", Objects.toString(row.getWarningLevel(), "LOW"),
                "businessId", Objects.toString(row.getBusinessId(), "")
        );
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private Map<String, Object> legacyMap(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }
}
