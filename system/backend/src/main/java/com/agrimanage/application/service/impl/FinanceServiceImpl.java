package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsPayableEntity;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryInboundEntity;
import com.agrimanage.infrastructure.persistence.entity.InvoiceRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.PaymentRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.ProfitSnapshotEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderItemEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierEntity;
import com.agrimanage.infrastructure.persistence.entity.ThreeWayMatchRecordEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsPayableRepository;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryInboundRepository;
import com.agrimanage.infrastructure.persistence.repository.InvoiceRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.PaymentRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.ProfitSnapshotRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseOrderRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderItemRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierRepository;
import com.agrimanage.infrastructure.persistence.repository.ThreeWayMatchRecordRepository;
import com.agrimanage.interfaces.dto.FinanceDashboardResponse;
import com.agrimanage.interfaces.dto.InvoiceRequest;
import com.agrimanage.interfaces.dto.InvoiceResponse;
import com.agrimanage.interfaces.dto.LinkPurchaseRequest;
import com.agrimanage.interfaces.dto.ProfitDrilldownResponse;
import com.agrimanage.interfaces.dto.ProfitResponse;
import com.agrimanage.interfaces.dto.ThreeWayMatchRequest;
import com.agrimanage.interfaces.dto.ThreeWayMatchResponse;
import com.agrimanage.interfaces.service.FinanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 财务服务实现
 * 关键规则:
 * - 三单匹配后才能挂账: purchase_order + inbound + invoice 必须全部匹配
 * - 进项发票认证后7日内关联采购
 * - 入库30天未到票: 冻结该批次成本并暂停供应商付款
 * - 双口径利润: 含补贴 / 不含补贴
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FinanceServiceImpl implements FinanceService {

    private final InvoiceRecordRepository invoiceRecordRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final InventoryInboundRepository inventoryInboundRepository;
    private final ThreeWayMatchRecordRepository threeWayMatchRecordRepository;
    private final ProfitSnapshotRepository profitSnapshotRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final AccountsPayableRepository accountsPayableRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final SupplierRepository supplierRepository;
    private final CustomerRepository customerRepository;
    private final SalesOrderItemRepository salesOrderItemRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final ProductRepository productRepository;

    /**
     * 创建发票
     * invoice_no 必须匹配外部发票号码
     */
    @Override
    public InvoiceResponse createInvoice(InvoiceRequest req) {
        // 检查发票号唯一性
        Optional<InvoiceRecordEntity> existing = invoiceRecordRepository.findByInvoiceNo(req.getInvoiceNo());
        if (existing.isPresent()) {
            throw BusinessException.conflict("发票号 " + req.getInvoiceNo() + " 已存在");
        }

        InvoiceRecordEntity invoice = new InvoiceRecordEntity();
        invoice.setInvoiceNo(req.getInvoiceNo());
        invoice.setOrderId(req.getOrderId());
        invoice.setSupplierId(req.getSupplierId());
        invoice.setInvoiceType(req.getInvoiceType());
        invoice.setAmount(req.getAmount());
        invoice.setTaxAmount(req.getTaxAmount());
        invoice.setIssueDate(req.getIssueDate() != null ? req.getIssueDate() : LocalDate.now());
        invoice.setCreatedAt(LocalDateTime.now());

        InvoiceRecordEntity saved = invoiceRecordRepository.save(invoice);
        return toInvoiceResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoices() {
        return invoiceRecordRepository.findAll().stream()
                .map(this::toInvoiceResponse)
                .collect(Collectors.toList());
    }

    /**
     * 发票认证
     * 标记发票为已认证，设置 certification_date = now
     */
    @Override
    public void certifyInvoice(Long id) {
        InvoiceRecordEntity invoice = invoiceRecordRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("发票", id));

        if (invoice.getCertificationDate() != null) {
            throw BusinessException.conflict("发票 " + invoice.getInvoiceNo() + " 已认证，不可重复认证");
        }

        invoice.setCertificationDate(LocalDate.now());
        invoiceRecordRepository.save(invoice);
    }

    /**
     * 关联采购订单
     * 规则: 进项发票认证后7日内关联（认证日期后7天内必须关联采购订单）
     * 未认证的发票不能关联
     */
    @Override
    public void linkPurchase(Long invoiceId, LinkPurchaseRequest req) {
        InvoiceRecordEntity invoice = invoiceRecordRepository.findById(invoiceId)
                .orElseThrow(() -> BusinessException.notFound("发票", invoiceId));

        // 必须已认证
        if (invoice.getCertificationDate() == null) {
            throw BusinessException.badRequest("发票未认证，无法关联采购订单");
        }

        // 认证后7日内关联
        long daysSinceCert = ChronoUnit.DAYS.between(invoice.getCertificationDate(), LocalDate.now());
        if (daysSinceCert > 7) {
            throw BusinessException.badRequest("进项发票认证后已超过7日（" + daysSinceCert + "天），无法关联采购订单。"
                    + "认证日期: " + invoice.getCertificationDate());
        }

        // 验证采购订单存在
        PurchaseOrderEntity po = purchaseOrderRepository.findById(req.getPurchaseOrderId())
                .orElseThrow(() -> BusinessException.notFound("采购订单", req.getPurchaseOrderId()));

        invoice.setLinkedPurchaseId(req.getPurchaseOrderId());
        invoice.setLinkDate(LocalDate.now());
        invoiceRecordRepository.save(invoice);
    }

    /**
     * 三单匹配
     * 规则: purchase_order + inbound + invoice 必须全部存在且金额匹配(tolerance 1%)
     * 匹配成功后可以挂账
     */
    @Override
    public ThreeWayMatchResponse match(ThreeWayMatchRequest req) {
        // 验证三单存在
        PurchaseOrderEntity po = purchaseOrderRepository.findById(req.getPurchaseOrderId())
                .orElseThrow(() -> BusinessException.notFound("采购订单", req.getPurchaseOrderId()));

        InventoryInboundEntity inbound = inventoryInboundRepository.findById(req.getInboundId())
                .orElseThrow(() -> BusinessException.notFound("入库单", req.getInboundId()));

        InvoiceRecordEntity invoice = invoiceRecordRepository.findById(req.getInvoiceId())
                .orElseThrow(() -> BusinessException.notFound("发票", req.getInvoiceId()));

        // 检查是否已存在匹配记录
        Optional<ThreeWayMatchRecordEntity> existing = threeWayMatchRecordRepository
                .findByPurchaseOrderId(req.getPurchaseOrderId());
        if (existing.isPresent() && "MATCHED".equals(existing.get().getMatchStatus())) {
            throw BusinessException.conflict("该采购订单已完成三单匹配");
        }

        // 金额校验: tolerance 1%
        BigDecimal poAmount = po.getTotalAmount() != null ? po.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal inboundAmount = inbound.getTotalAmount() != null ? inbound.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal invoiceAmount = invoice.getAmount() != null ? invoice.getAmount() : BigDecimal.ZERO;

        BigDecimal tolerance = poAmount.multiply(new BigDecimal("0.01")).abs();
        BigDecimal diffPOInbound = poAmount.subtract(inboundAmount).abs();
        BigDecimal diffPOInvoice = poAmount.subtract(invoiceAmount).abs();

        ThreeWayMatchRecordEntity match = new ThreeWayMatchRecordEntity();
        match.setPurchaseOrderId(req.getPurchaseOrderId());
        match.setInboundId(req.getInboundId());
        match.setInvoiceId(req.getInvoiceId());
        match.setCreatedAt(LocalDateTime.now());

        if (diffPOInbound.compareTo(tolerance) <= 0 && diffPOInvoice.compareTo(tolerance) <= 0) {
            match.setMatchStatus("MATCHED");
        } else {
            match.setMatchStatus("MISMATCH");
        }

        ThreeWayMatchRecordEntity saved = threeWayMatchRecordRepository.save(match);

        ThreeWayMatchResponse response = new ThreeWayMatchResponse();
        response.setId(saved.getId());
        response.setPurchaseOrderId(saved.getPurchaseOrderId());
        response.setInboundId(saved.getInboundId());
        response.setInvoiceId(saved.getInvoiceId());
        response.setMatchStatus(saved.getMatchStatus());
        response.setCreatedAt(saved.getCreatedAt());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ThreeWayMatchResponse getMatch(Long id) {
        ThreeWayMatchRecordEntity match = threeWayMatchRecordRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("三单匹配记录", id));

        ThreeWayMatchResponse response = new ThreeWayMatchResponse();
        response.setId(match.getId());
        response.setPurchaseOrderId(match.getPurchaseOrderId());
        response.setInboundId(match.getInboundId());
        response.setInvoiceId(match.getInvoiceId());
        response.setMatchStatus(match.getMatchStatus());
        response.setCreatedAt(match.getCreatedAt());
        return response;
    }

    /**
     * 获取利润概览
     * 双口径: 含补贴利润 / 不含补贴利润
     */
    @Override
    @Transactional(readOnly = true)
    public ProfitResponse getProfit() {
        LocalDate today = LocalDate.now();
        List<ProfitSnapshotEntity> snapshots = profitSnapshotRepository.findBySnapshotDate(today);

        if (snapshots.isEmpty()) {
            // 从实际数据计算
            return calculateProfitFromData();
        }

        // 汇总当日快照
        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal withSubsidy = BigDecimal.ZERO;
        BigDecimal withoutSubsidy = BigDecimal.ZERO;

        for (ProfitSnapshotEntity ps : snapshots) {
            totalRevenue = totalRevenue.add(ps.getTotalRevenue() != null ? ps.getTotalRevenue() : BigDecimal.ZERO);
            totalCost = totalCost.add(ps.getTotalCost() != null ? ps.getTotalCost() : BigDecimal.ZERO);
            withSubsidy = withSubsidy.add(ps.getWithSubsidyProfit() != null ? ps.getWithSubsidyProfit() : BigDecimal.ZERO);
            withoutSubsidy = withoutSubsidy.add(ps.getWithoutSubsidyProfit() != null ? ps.getWithoutSubsidyProfit() : BigDecimal.ZERO);
        }

        ProfitResponse response = new ProfitResponse();
        response.setTotalRevenue(totalRevenue);
        response.setTotalCost(totalCost);
        response.setGrossProfit(totalRevenue.subtract(totalCost));
        response.setWithSubsidyProfit(withSubsidy);
        response.setWithoutSubsidyProfit(withoutSubsidy);
        response.setSnapshotDate(today);
        return response;
    }

    private ProfitResponse calculateProfitFromData() {
        // Sum from receivables (revenue proxy) and payables (cost proxy)
        List<AccountsReceivableEntity> receivables = accountsReceivableRepository.findAll();
        List<AccountsPayableEntity> payables = accountsPayableRepository.findAll();

        BigDecimal totalRevenue = receivables.stream()
                .map(ar -> ar.getTotalAmount() != null ? ar.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCost = payables.stream()
                .map(ap -> ap.getTotalAmount() != null ? ap.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal grossProfit = totalRevenue.subtract(totalCost);

        ProfitResponse response = new ProfitResponse();
        response.setTotalRevenue(totalRevenue);
        response.setTotalCost(totalCost);
        response.setGrossProfit(grossProfit);
        response.setWithSubsidyProfit(grossProfit);
        response.setWithoutSubsidyProfit(grossProfit);
        response.setSnapshotDate(LocalDate.now());
        return response;
    }

    /**
     * 利润下钻（月度明细）
     * 计算月度的 avg/max/min 利润率
     */
    @Override
    @Transactional(readOnly = true)
    public ProfitDrilldownResponse getProfitDrilldown() {
        LocalDate now = LocalDate.now();
        LocalDate sixMonthsAgo = now.minusMonths(6);

        List<ProfitSnapshotEntity> snapshots = profitSnapshotRepository
                .findBySnapshotDateBetween(sixMonthsAgo, now);

        List<ProfitResponse> monthlySnapshots = new ArrayList<>();
        BigDecimal totalMargin = BigDecimal.ZERO;
        BigDecimal maxMargin = BigDecimal.ZERO;
        BigDecimal minMargin = null;
        int monthCount = 0;

        if (!snapshots.isEmpty()) {
            // Group by month
            snapshots.stream()
                    .collect(Collectors.groupingBy(s -> s.getSnapshotDate().withDayOfMonth(1)))
                    .forEach((month, monthSnapshots) -> {
                        BigDecimal rev = monthSnapshots.stream()
                                .map(s -> s.getTotalRevenue() != null ? s.getTotalRevenue() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        BigDecimal cost = monthSnapshots.stream()
                                .map(s -> s.getTotalCost() != null ? s.getTotalCost() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                        ProfitResponse pr = new ProfitResponse();
                        pr.setSnapshotDate(month);
                        pr.setTotalRevenue(rev);
                        pr.setTotalCost(cost);
                        pr.setGrossProfit(rev.subtract(cost));
                        monthlySnapshots.add(pr);
                    });

            monthlySnapshots.sort(Comparator.comparing(ProfitResponse::getSnapshotDate));

            // Calculate margins
            for (ProfitResponse pr : monthlySnapshots) {
                if (pr.getTotalRevenue().compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal margin = pr.getGrossProfit()
                            .divide(pr.getTotalRevenue(), 4, RoundingMode.HALF_UP)
                            .multiply(new BigDecimal("100"));
                    totalMargin = totalMargin.add(margin);
                    monthCount++;

                    if (margin.compareTo(maxMargin) > 0) {
                        maxMargin = margin;
                    }
                    if (minMargin == null || margin.compareTo(minMargin) < 0) {
                        minMargin = margin;
                    }
                }
            }
        }

        ProfitDrilldownResponse response = new ProfitDrilldownResponse();
        response.setMonthlySnapshots(monthlySnapshots);
        response.setAvgMargin(monthCount > 0
                ? totalMargin.divide(BigDecimal.valueOf(monthCount), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        response.setMaxMargin(maxMargin);
        response.setMinMargin(minMargin != null ? minMargin : BigDecimal.ZERO);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getProductProfit() {
        Map<Long, Map<String, Object>> grouped = new LinkedHashMap<>();

        for (SalesOrderItemEntity item : salesOrderItemRepository.findAll()) {
            Long productId = item.getProductId();
            if (productId == null) {
                continue;
            }
            Map<String, Object> row = grouped.computeIfAbsent(productId, id -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("productId", id);
                m.put("productName", productRepository.findById(id).map(ProductEntity::getName).orElse("产品" + id));
                m.put("sales", BigDecimal.ZERO);
                m.put("cost", BigDecimal.ZERO);
                m.put("grossProfit", BigDecimal.ZERO);
                m.put("grossMargin", BigDecimal.ZERO);
                return m;
            });

            BigDecimal sales = item.getSubtotal() != null
                    ? item.getSubtotal()
                    : safe(item.getUnitPrice()).multiply(safe(item.getQuantity()));
            BigDecimal unitCost = inventoryBatchRepository.findById(item.getBatchId() == null ? -1L : item.getBatchId())
                    .map(InventoryBatchEntity::getUnitPrice)
                    .orElse(safe(item.getUnitPrice()).multiply(new BigDecimal("0.78")));
            BigDecimal cost = unitCost.multiply(safe(item.getQuantity()));

            row.put("sales", ((BigDecimal) row.get("sales")).add(sales));
            row.put("cost", ((BigDecimal) row.get("cost")).add(cost));
            BigDecimal grossProfit = ((BigDecimal) row.get("sales")).subtract((BigDecimal) row.get("cost"));
            row.put("grossProfit", grossProfit);
            BigDecimal totalSales = (BigDecimal) row.get("sales");
            row.put("grossMargin", totalSales.compareTo(BigDecimal.ZERO) > 0
                    ? grossProfit.divide(totalSales, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
                    : BigDecimal.ZERO);
        }

        return new ArrayList<>(grouped.values());
    }

    private BigDecimal safe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * 财务仪表盘
     * - 应收总额、应付总额
     * - 今日回款、今日付款
     * - 逾期笔数/金额
     */
    @Override
    @Transactional(readOnly = true)
    public FinanceDashboardResponse getDashboard() {
        LocalDate today = LocalDate.now();

        // 应收总额
        BigDecimal totalReceivables = accountsReceivableRepository.findAll().stream()
                .filter(ar -> !"PAID".equals(ar.getStatus()))
                .map(ar -> ar.getBalance() != null ? ar.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 应付总额
        BigDecimal totalPayables = accountsPayableRepository.findAll().stream()
                .filter(ap -> !"PAID".equals(ap.getStatus()))
                .map(ap -> ap.getBalance() != null ? ap.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 今日回款
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime todayEnd = today.plusDays(1).atStartOfDay();
        BigDecimal collectedToday = paymentRecordRepository.findAll().stream()
                .filter(p -> p.getReceivableId() != null)
                .filter(p -> p.getPaymentDate() != null
                        && !p.getPaymentDate().isBefore(todayStart)
                        && p.getPaymentDate().isBefore(todayEnd))
                .map(p -> p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 今日付款
        BigDecimal paidToday = paymentRecordRepository.findAll().stream()
                .filter(p -> p.getPayableId() != null)
                .filter(p -> p.getPaymentDate() != null
                        && !p.getPaymentDate().isBefore(todayStart)
                        && p.getPaymentDate().isBefore(todayEnd))
                .map(p -> p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 逾期应收
        List<AccountsReceivableEntity> overdueList = accountsReceivableRepository.findAll().stream()
                .filter(ar -> ar.getDueDate() != null && ar.getDueDate().isBefore(today))
                .filter(ar -> !"PAID".equals(ar.getStatus()))
                .collect(Collectors.toList());

        int overdueCount = overdueList.size();
        BigDecimal overdueAmount = overdueList.stream()
                .map(ar -> ar.getBalance() != null ? ar.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        FinanceDashboardResponse response = new FinanceDashboardResponse();
        response.setTotalReceivables(totalReceivables);
        response.setTotalPayables(totalPayables);
        response.setCollectedToday(collectedToday);
        response.setPaidToday(paidToday);
        response.setOverdueCount(overdueCount);
        response.setOverdueAmount(overdueAmount);
        return response;
    }

    private InvoiceResponse toInvoiceResponse(InvoiceRecordEntity invoice) {
        String supplierName = null;
        if (invoice.getSupplierId() != null) {
            supplierName = supplierRepository.findById(invoice.getSupplierId())
                    .map(SupplierEntity::getName)
                    .orElse(null);
        }

        InvoiceResponse resp = new InvoiceResponse();
        resp.setId(invoice.getId());
        resp.setInvoiceNo(invoice.getInvoiceNo());
        resp.setOrderId(invoice.getOrderId());
        resp.setSupplierId(invoice.getSupplierId());
        resp.setSupplierName(supplierName);
        resp.setInvoiceType(invoice.getInvoiceType());
        resp.setAmount(invoice.getAmount());
        resp.setTaxAmount(invoice.getTaxAmount());
        resp.setIssueDate(invoice.getIssueDate());
        resp.setCertificationDate(invoice.getCertificationDate());
        resp.setLinkedPurchaseId(invoice.getLinkedPurchaseId());
        resp.setLinkDate(invoice.getLinkDate());
        resp.setCreatedAt(invoice.getCreatedAt());
        return resp;
    }
}
