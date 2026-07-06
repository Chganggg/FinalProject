package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PesticideTraceRequest;
import com.agrimanage.interfaces.dto.ReceivableResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Compatibility endpoints for older static pages.
 *
 * <p>The canonical contracts live in the module-specific APIs, for example
 * /api/dashboard/boss and /api/pesticide-traces. These aliases keep already
 * generated pages from falling through to Spring's static-resource handler.
 */
@RequestMapping("/api")
public interface LegacyFrontendApi {

    @GetMapping("/boss/metrics")
    ApiResult<Map<String, Object>> bossMetrics();

    @GetMapping("/boss/salesman-ranking")
    ApiResult<List<Map<String, Object>>> bossSalesmanRanking();

    @GetMapping("/boss/overdue-risks")
    ApiResult<List<Map<String, Object>>> bossOverdueRisks();

    @GetMapping("/boss/bad-debt")
    ApiResult<Map<String, Object>> bossBadDebt();

    @GetMapping("/boss/region-drilldown")
    ApiResult<List<Map<String, Object>>> bossRegionDrilldown();

    @GetMapping("/boss/risk-warnings")
    ApiResult<List<Map<String, Object>>> bossRiskWarnings();

    @GetMapping("/boss/report/export")
    ApiResult<Void> bossReportExport();

    @PostMapping("/customers/{customerId}/unlock-credit")
    ApiResult<Void> unlockCustomerCredit(@PathVariable @NotNull Long customerId,
                                         @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/pesticide/trace")
    ApiResult<?> createPesticideTrace(@Valid @RequestBody PesticideTraceRequest request);

    @GetMapping("/pesticide/trace")
    ApiResult<?> listPesticideTraces(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "30") int limit);

    @GetMapping("/pesticide/trace/search")
    ApiResult<?> searchPesticideTrace(@RequestParam String q);

    @PutMapping("/pesticide/trace/{id}/sign")
    ApiResult<Void> signPesticideTrace(@PathVariable @NotNull Long id);

    @PutMapping("/pesticide/trace/{id}/archive")
    ApiResult<Void> archivePesticideTrace(@PathVariable @NotNull Long id);

    @GetMapping("/pesticide/trace/compliance")
    ApiResult<Map<String, Object>> pesticideTraceCompliance();

    @GetMapping("/finance/ar")
    ApiResult<List<ReceivableResponse>> listReceivables();
}
