package com.agrimanage.interfaces.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/reports")
public interface ReportApi {

    @GetMapping("/inventory")
    ResponseEntity<byte[]> inventoryReport();

    @GetMapping("/sales")
    ResponseEntity<byte[]> salesReport();

    @GetMapping("/finance")
    ResponseEntity<byte[]> financeReport();

    @GetMapping("/purchase")
    ResponseEntity<byte[]> purchaseReport();

    @GetMapping("/pesticide-trace")
    ResponseEntity<byte[]> pesticideTraceReport();

    @GetMapping("/audit")
    ResponseEntity<byte[]> auditReport();
}
