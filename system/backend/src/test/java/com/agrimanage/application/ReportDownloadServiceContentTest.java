package com.agrimanage.application;

import com.agrimanage.application.service.ReportDownloadService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class ReportDownloadServiceContentTest extends BaseServiceTest {

    @Autowired
    private ReportDownloadService reportDownloadService;

    @Test
    void exportsContainFilteredBusinessRows() {
        String auditCsv = body(reportDownloadService.auditLogs("sales01", null, null, "CREDIT_APPLICATION").getBody());
        String salesCsv = body(reportDownloadService.salesReport().getBody());
        String bossCsv = body(reportDownloadService.bossDashboard().getBody());

        assertThat(auditCsv)
                .contains("审计日志")
                .contains("提交郑州绿丰合作社赊销审批34800元")
                .doesNotContain("提交56万元春耕采购审批");
        assertThat(salesCsv)
                .contains("销售报表")
                .contains("SO-DEMO-9001");
        assertThat(bossCsv)
                .contains("老板经营看板")
                .contains("逾期应收ID")
                .contains("9002");
    }

    private String body(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
