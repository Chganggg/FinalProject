package com.agrimanage.adapter.web;

import com.agrimanage.application.service.ReportDownloadService;
import com.agrimanage.interfaces.service.AuditService;
import com.agrimanage.interfaces.service.DecisionControlService;
import com.agrimanage.interfaces.service.ReportService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExportDownloadControllerTest {

    @Test
    void auditExportReturnsDownloadableCsvResponse() {
        ReportDownloadService downloads = mock(ReportDownloadService.class);
        when(downloads.auditLogs("boss", null, null, "APPROVAL"))
                .thenReturn(csv("audit-logs.csv", "导出类型,审计日志\n时间,用户,业务类型\n2026-01-01,boss,APPROVAL\n"));
        AuditController controller = new AuditController(mock(AuditService.class), downloads);

        ResponseEntity<byte[]> response = controller.exportLogs("boss", null, null, "APPROVAL");

        assertThat(response.getHeaders().getFirst("Content-Disposition"))
                .contains("attachment")
                .contains("audit-logs");
        assertThat(new String(response.getBody(), StandardCharsets.UTF_8)).contains("boss,APPROVAL");
    }

    @Test
    void bossDashboardExportReturnsDownloadableCsvResponse() {
        ReportDownloadService downloads = mock(ReportDownloadService.class);
        when(downloads.bossDashboard())
                .thenReturn(csv("boss-dashboard.csv", "导出类型,老板经营看板\n指标,数值\n当日销售额,1000\n"));
        DecisionControlController controller = new DecisionControlController(mock(DecisionControlService.class), downloads);

        ResponseEntity<byte[]> response = controller.exportData();

        assertThat(response.getHeaders().getFirst("Content-Disposition"))
                .contains("attachment")
                .contains("boss-dashboard");
        assertThat(new String(response.getBody(), StandardCharsets.UTF_8)).contains("当日销售额,1000");
    }

    @Test
    void reportExportReturnsDownloadableCsvResponse() {
        ReportDownloadService downloads = mock(ReportDownloadService.class);
        when(downloads.salesReport())
                .thenReturn(csv("sales-report.csv", "导出类型,销售报表\n订单号,客户ID\nSO-1,1\n"));
        ReportController controller = new ReportController(mock(ReportService.class), downloads);

        ResponseEntity<byte[]> response = controller.salesReport();

        assertThat(response.getHeaders().getFirst("Content-Disposition"))
                .contains("attachment")
                .contains("sales-report");
        assertThat(new String(response.getBody(), StandardCharsets.UTF_8)).contains("SO-1,1");
    }

    private ResponseEntity<byte[]> csv(String filename, String content) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(content.getBytes(StandardCharsets.UTF_8));
    }
}
