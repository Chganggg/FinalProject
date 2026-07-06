package com.agrimanage.adapter.web;

import com.agrimanage.application.service.ReportDownloadService;
import com.agrimanage.interfaces.rest.ReportApi;
import com.agrimanage.interfaces.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReportController implements ReportApi {
    private final ReportService reportService;
    private final ReportDownloadService reportDownloadService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ResponseEntity<byte[]> inventoryReport() {
        reportService.reportInventory();
        return reportDownloadService.inventoryReport();
    }

    @Override
    public ResponseEntity<byte[]> salesReport() {
        reportService.reportSales();
        return reportDownloadService.salesReport();
    }

    @Override
    public ResponseEntity<byte[]> financeReport() {
        reportService.reportFinance();
        return reportDownloadService.financeReport();
    }

    @Override
    public ResponseEntity<byte[]> purchaseReport() {
        reportService.reportPurchase();
        return reportDownloadService.purchaseReport();
    }

    @Override
    public ResponseEntity<byte[]> pesticideTraceReport() {
        reportService.reportPesticideTrace();
        return reportDownloadService.pesticideTraceReport();
    }

    @Override
    public ResponseEntity<byte[]> auditReport() {
        reportService.reportAudit();
        return reportDownloadService.auditLogs(null, null, null, null);
    }
}
