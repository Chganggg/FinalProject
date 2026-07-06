package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.BadDebtRateResponse;
import com.agrimanage.interfaces.dto.BossDashboardResponse;
import com.agrimanage.interfaces.dto.ComplianceCheckResponse;
import com.agrimanage.interfaces.dto.OverdueRiskResponse;
import com.agrimanage.interfaces.dto.RegionDrilldownResponse;
import com.agrimanage.interfaces.dto.SalesmanRankingResponse;
import com.agrimanage.interfaces.service.BossDashboardService;
import com.agrimanage.interfaces.service.DecisionControlService;
import com.agrimanage.interfaces.service.PesticideTraceService;
import com.agrimanage.interfaces.service.ReceivableService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class LegacyFrontendControllerTest {

    @Mock
    private BossDashboardService bossDashboardService;

    @Mock
    private DecisionControlService decisionControlService;

    @Mock
    private PesticideTraceService pesticideTraceService;

    @Mock
    private ReceivableService receivableService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new LegacyFrontendController(bossDashboardService, decisionControlService, pesticideTraceService, receivableService)
        ).build();
    }

    @Test
    @DisplayName("旧老板看板指标路径不再落入静态资源 404")
    void legacyBossMetricsPathReturnsDashboardData() throws Exception {
        BossDashboardResponse dashboard = new BossDashboardResponse();
        dashboard.setDailySales(new BigDecimal("12000.00"));
        dashboard.setDailyPayments(new BigDecimal("8000.00"));
        dashboard.setDailyNewCredit(new BigDecimal("3000.00"));
        dashboard.setInventoryCapital(new BigDecimal("50000.00"));
        dashboard.setCreditRatio(new BigDecimal("35.5"));
        when(bossDashboardService.getDashboard()).thenReturn(dashboard);

        mockMvc.perform(get("/api/boss/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.todaySales").value(12000.00))
                .andExpect(jsonPath("$.data.todayPayment").value(8000.00))
                .andExpect(jsonPath("$.data.newCredit").value(3000.00))
                .andExpect(jsonPath("$.data.inventoryValue").value(50000.00));
    }

    @Test
    @DisplayName("旧老板看板列表路径返回前端所需字段")
    void legacyBossListPathsReturnMappedFields() throws Exception {
        when(bossDashboardService.getSalesmanRanking()).thenReturn(List.of(
                new SalesmanRankingResponse("sales01", new BigDecimal("6000"), new BigDecimal("5000"),
                        new BigDecimal("1000"), 1, "华东")
        ));
        when(bossDashboardService.getOverdueRisk()).thenReturn(
                new OverdueRiskResponse(1, new BigDecimal("1200"), BigDecimal.ZERO, List.of("张三农资"))
        );
        when(bossDashboardService.getBadDebtRate()).thenReturn(
                new BadDebtRateResponse(new BigDecimal("1.5"), new BigDecimal("2.0"), "LOW")
        );
        when(bossDashboardService.getRegionDrilldown()).thenReturn(List.of(
                new RegionDrilldownResponse("华东", new BigDecimal("30000"), new BigDecimal("28000"),
                        new BigDecimal("7.14"), false)
        ));

        mockMvc.perform(get("/api/boss/salesman-ranking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("sales01"))
                .andExpect(jsonPath("$.data[0].totalSales").value(6000));
        mockMvc.perform(get("/api/boss/overdue-risks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].customerName").value("张三农资"));
        mockMvc.perform(get("/api/boss/bad-debt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rate").value(1.5));
        mockMvc.perform(get("/api/boss/region-drilldown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].region").value("华东"));
    }

    @Test
    @DisplayName("旧农药合规路径返回完整率和签名率")
    void legacyPesticideCompliancePathReturnsCalculatedRates() throws Exception {
        when(pesticideTraceService.checkCompliance()).thenReturn(
                new ComplianceCheckResponse(10, 8, 6, 1, false, List.of("签名缺失"))
        );

        mockMvc.perform(get("/api/pesticide/trace/compliance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRecords").value(10))
                .andExpect(jsonPath("$.data.completenessRate").value(90.00))
                .andExpect(jsonPath("$.data.signRate").value(80.00))
                .andExpect(jsonPath("$.data.issues", hasSize(1)));
    }
}
