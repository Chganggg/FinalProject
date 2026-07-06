package com.agrimanage.application.service;

import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.AuditLogEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.PaymentRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.PesticideTraceRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.AuditLogRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.PaymentRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.PesticideTraceRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseOrderRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderRepository;
import com.agrimanage.interfaces.dto.BossDashboardResponse;
import com.agrimanage.interfaces.dto.SalesmanRankingResponse;
import com.agrimanage.interfaces.service.BossDashboardService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReportDownloadService {

    private final AuditLogRepository auditLogRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PesticideTraceRecordRepository pesticideTraceRecordRepository;
    private final BossDashboardService bossDashboardService;

    public ResponseEntity<byte[]> auditLogs(String username, LocalDateTime start, LocalDateTime end, String businessType) {
        StringBuilder csv = header("审计日志");
        csv.append("时间,用户,业务类型,业务ID,操作,详情\n");
        auditLogRepository.findAll().stream()
                .filter(log -> username == null || username.equals(log.getUsername()))
                .filter(log -> businessType == null || businessType.equals(log.getBusinessType()))
                .filter(log -> start == null || (log.getCreatedAt() != null && !log.getCreatedAt().isBefore(start)))
                .filter(log -> end == null || (log.getCreatedAt() != null && !log.getCreatedAt().isAfter(end)))
                .forEach(log -> csv.append(row(
                        log.getCreatedAt(), log.getUsername(), log.getBusinessType(),
                        log.getBusinessId(), log.getAction(), log.getDetail())));
        return download("audit-logs.csv", csv.toString());
    }

    public ResponseEntity<byte[]> bossDashboard() {
        BossDashboardResponse dashboard = bossDashboardService.getDashboard();
        StringBuilder csv = header("老板经营看板");
        csv.append("指标,数值\n");
        csv.append(row("当日销售额", dashboard.getDailySales()));
        csv.append(row("当日回款额", dashboard.getDailyPayments()));
        csv.append(row("新增赊销额", dashboard.getDailyNewCredit()));
        csv.append(row("库存资金占用", dashboard.getInventoryCapital()));
        csv.append(row("赊销占比", dashboard.getCreditRatio()));
        csv.append(row("坏账率", dashboard.getBadDebtRate()));

        csv.append("\n业务员,销售额,回款额,赊销额,区域\n");
        for (SalesmanRankingResponse ranking : bossDashboardService.getSalesmanRanking()) {
            csv.append(row(ranking.getSalesPerson(), ranking.getSalesAmount(),
                    ranking.getPaymentAmount(), ranking.getCreditAmount(), ranking.getRegion()));
        }

        csv.append("\n逾期应收ID,客户ID,余额,到期日,状态,冻结信用\n");
        accountsReceivableRepository.findAll().stream()
                .filter(ar -> ar.getBalance() != null && ar.getBalance().compareTo(BigDecimal.ZERO) > 0)
                .forEach(ar -> csv.append(row(ar.getId(), ar.getCustomerId(), ar.getBalance(),
                        ar.getDueDate(), ar.getStatus(), ar.getFreezeCredit())));
        return download("boss-dashboard.csv", csv.toString());
    }

    public ResponseEntity<byte[]> inventoryReport() {
        StringBuilder csv = header("库存报表");
        csv.append("批次号,产品ID,仓库ID,库位ID,总数量,可用数量,锁定数量,效期,状态\n");
        for (InventoryBatchEntity batch : inventoryBatchRepository.findAll()) {
            csv.append(row(batch.getBatchNo(), batch.getProductId(), batch.getWarehouseId(),
                    batch.getLocationId(), batch.getQuantity(), batch.getAvailableQuantity(),
                    batch.getLockedQuantity(), batch.getExpiryDate(), batch.getStatus()));
        }
        return download("inventory-report.csv", csv.toString());
    }

    public ResponseEntity<byte[]> salesReport() {
        StringBuilder csv = header("销售报表");
        csv.append("订单号,客户ID,业务员,订单日期,总额,优惠,实收,付款方式,赊销,状态\n");
        for (SalesOrderEntity order : salesOrderRepository.findAll()) {
            csv.append(row(order.getOrderNo(), order.getCustomerId(), order.getSalesPerson(),
                    order.getOrderDate(), order.getTotalAmount(), order.getDiscountAmount(),
                    order.getFinalAmount(), order.getPaymentMethod(), order.getIsCredit(), order.getStatus()));
        }
        return download("sales-report.csv", csv.toString());
    }

    public ResponseEntity<byte[]> financeReport() {
        StringBuilder csv = header("财务报表");
        csv.append("应收ID,客户ID,订单ID,总额,已收,余额,到期日,状态,冻结信用\n");
        for (AccountsReceivableEntity ar : accountsReceivableRepository.findAll()) {
            csv.append(row(ar.getId(), ar.getCustomerId(), ar.getOrderId(), ar.getTotalAmount(),
                    ar.getPaidAmount(), ar.getBalance(), ar.getDueDate(), ar.getStatus(), ar.getFreezeCredit()));
        }
        csv.append("\n回款单号,应收ID,金额,方式,日期,状态\n");
        for (PaymentRecordEntity payment : paymentRecordRepository.findAll()) {
            csv.append(row(payment.getPaymentNo(), payment.getReceivableId(), payment.getAmount(),
                    payment.getPaymentMethod(), payment.getPaymentDate(), payment.getStatus()));
        }
        return download("finance-report.csv", csv.toString());
    }

    public ResponseEntity<byte[]> purchaseReport() {
        StringBuilder csv = header("采购报表");
        csv.append("采购单号,计划ID,供应商ID,仓库ID,总额,状态,付款条件,创建人\n");
        for (PurchaseOrderEntity order : purchaseOrderRepository.findAll()) {
            csv.append(row(order.getOrderNo(), order.getPlanId(), order.getSupplierId(),
                    order.getWarehouseId(), order.getTotalAmount(), order.getStatus(),
                    order.getPaymentTerms(), order.getCreatedBy()));
        }
        return download("purchase-report.csv", csv.toString());
    }

    public ResponseEntity<byte[]> pesticideTraceReport() {
        StringBuilder csv = header("农药流向报表");
        csv.append("批次号,产品ID,销售日期,客户名称,证件号,合作社代码,购买用途,数量,业务员,毒性,签收,归档\n");
        for (PesticideTraceRecordEntity trace : pesticideTraceRecordRepository.findAll()) {
            csv.append(row(trace.getBatchNo(), trace.getProductId(), trace.getSaleDate(),
                    trace.getCustomerName(), trace.getIdNumber(), trace.getCooperativeCode(),
                    trace.getPurchasePurpose(), trace.getQuantity(), trace.getSalesPerson(),
                    trace.getToxicityLevel(), trace.getSignature(), trace.getArchived()));
        }
        return download("pesticide-trace-report.csv", csv.toString());
    }

    private StringBuilder header(String reportName) {
        return new StringBuilder()
                .append('\uFEFF')
                .append("导出类型,").append(escape(reportName)).append("\n")
                .append("导出时间,").append(LocalDateTime.now()).append("\n\n");
    }

    private String row(Object... values) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(escape(values[i]));
        }
        return line.append('\n').toString();
    }

    private String escape(Object value) {
        String text = Objects.toString(value, "");
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private ResponseEntity<byte[]> download(String filename, String content) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes);
    }
}
