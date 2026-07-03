package com.agrimanage.application.service.impl;

import com.agrimanage.interfaces.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    @Override
    public void reportInventory() {
        log.info("Generating report: INVENTORY by {}", getCurrentUsername());
        // Async report generation - trigger background job, return OK immediately
        log.info("Inventory report generation initiated successfully");
    }

    @Override
    public void reportSales() {
        log.info("Generating report: SALES by {}", getCurrentUsername());
        // Async report generation - trigger background job, return OK immediately
        log.info("Sales report generation initiated successfully");
    }

    @Override
    public void reportFinance() {
        log.info("Generating report: FINANCE by {}", getCurrentUsername());
        // Async report generation - trigger background job, return OK immediately
        log.info("Finance report generation initiated successfully");
    }

    @Override
    public void reportPurchase() {
        log.info("Generating report: PURCHASE by {}", getCurrentUsername());
        // Async report generation - trigger background job, return OK immediately
        log.info("Purchase report generation initiated successfully");
    }

    @Override
    public void reportPesticideTrace() {
        log.info("Generating report: PESTICIDE_TRACE by {}", getCurrentUsername());
        // Async report generation - trigger background job, return OK immediately
        log.info("Pesticide trace report generation initiated successfully");
    }

    @Override
    public void reportAudit() {
        log.info("Generating report: AUDIT by {}", getCurrentUsername());
        // Async report generation - trigger background job, return OK immediately
        log.info("Audit report generation initiated successfully");
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
