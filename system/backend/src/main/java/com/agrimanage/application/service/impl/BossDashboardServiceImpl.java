package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsPayableEntity;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.BusinessKpiSnapshotEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.PaymentRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.PesticideTraceRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesCreditApplicationEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesPerformanceRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.SystemRuleEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsPayableRepository;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.BusinessKpiSnapshotRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.PaymentRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.PesticideTraceRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesCreditApplicationRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesPerformanceRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.SystemRuleRepository;
import com.agrimanage.interfaces.dto.BadDebtRateResponse;
import com.agrimanage.interfaces.dto.BossDashboardResponse;
import com.agrimanage.interfaces.dto.CreditRatioResponse;
import com.agrimanage.interfaces.dto.InventoryCapitalResponse;
import com.agrimanage.interfaces.dto.NewCreditResponse;
import com.agrimanage.interfaces.dto.OverdueRiskResponse;
import com.agrimanage.interfaces.dto.PaymentsTodayResponse;
import com.agrimanage.interfaces.dto.PesticideComplianceResponse;
import com.agrimanage.interfaces.dto.RegionDrilldownResponse;
import com.agrimanage.interfaces.dto.SalesTodayResponse;
import com.agrimanage.interfaces.dto.SalesmanRankingResponse;
import com.agrimanage.interfaces.service.BossDashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BossDashboardServiceImpl implements BossDashboardService {

    private static final String RULE_INVENTORY_CAPITAL_WARNING = "INVENTORY_CAPITAL_WARNING";
    private static final String RULE_INVENTORY_CAPITAL_LOCK = "INVENTORY_CAPITAL_LOCK";
    private static final String RULE_CREDIT_RATIO_WARNING = "CREDIT_RATIO_WARNING";
    private static final String RULE_BAD_DEBT_RATE_THRESHOLD = "BAD_DEBT_RATE_THRESHOLD";

    private static final BigDecimal DEFAULT_INVENTORY_WARNING = new BigDecimal("0.35");
    private static final BigDecimal DEFAULT_INVENTORY_LOCK = new BigDecimal("0.60");
    private static final BigDecimal DEFAULT_CREDIT_RATIO_WARNING = new BigDecimal("0.40");
    private static final BigDecimal DEFAULT_BAD_DEBT_THRESHOLD = new BigDecimal("0.50");
    private static final int OVERDUE_90_DAYS = 90;

    private final SalesOrderRepository salesOrderRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final SalesCreditApplicationRepository salesCreditApplicationRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final AccountsPayableRepository accountsPayableRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final CustomerReceivableRepository customerReceivableRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final SystemRuleRepository systemRuleRepository;
    private final BusinessKpiSnapshotRepository businessKpiSnapshotRepository;
    private final SalesPerformanceRecordRepository salesPerformanceRecordRepository;
    private final PesticideTraceRecordRepository pesticideTraceRecordRepository;

    @Override
    public BossDashboardResponse getDashboard() {
        log.info("Generating boss dashboard...");

        SalesTodayResponse sales = getSalesToday();
        PaymentsTodayResponse payments = getPaymentsToday();
        NewCreditResponse credit = getNewCredit();
        InventoryCapitalResponse inventoryCapital = getInventoryCapital();
        CreditRatioResponse creditRatio = getCreditRatio();
        List<SalesmanRankingResponse> salesmen = getSalesmanRanking();
        OverdueRiskResponse overdue = getOverdueRisk();
        BadDebtRateResponse badDebt = getBadDebtRate();

        BossDashboardResponse response = new BossDashboardResponse();
        response.setDailySales(sales.getAmount());
        response.setDailyPayments(payments.getAmount());
        response.setDailyNewCredit(credit.getAmount());
        response.setInventoryCapital(inventoryCapital.getTotalInventoryValue());
        response.setCreditRatio(creditRatio.getCreditRatio());
        response.setCreditRatioWarning(creditRatio.getWarningLevel());
        response.setInventoryCapitalWarning(inventoryCapital.getWarningLevel());
        response.setTopSalesmen(salesmen != null ? salesmen.stream().limit(5).collect(Collectors.toList()) : List.of());
        response.setOverdueOrders(overdue.getOverdueCount());
        response.setOverdueAmount(overdue.getOverdueAmount());
        response.setBadDebtRate(badDebt.getBadDebtRate());

        return response;
    }

    @Override
    public SalesTodayResponse getSalesToday() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);

        List<SalesOrderEntity> todayOrders = salesOrderRepository.findByCreatedAtBetween(todayStart, todayEnd);

        BigDecimal todayAmount = todayOrders.stream()
                .map(o -> o.getFinalAmount() != null ? o.getFinalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int todayCount = todayOrders.size();

        // Compare to yesterday
        LocalDateTime yesterdayStart = LocalDate.now().minusDays(1).atStartOfDay();
        LocalDateTime yesterdayEnd = LocalDate.now().minusDays(1).atTime(LocalTime.MAX);
        List<SalesOrderEntity> yesterdayOrders = salesOrderRepository.findByCreatedAtBetween(yesterdayStart, yesterdayEnd);
        BigDecimal yesterdayAmount = yesterdayOrders.stream()
                .map(o -> o.getFinalAmount() != null ? o.getFinalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal compareToYesterday;
        if (yesterdayAmount.compareTo(BigDecimal.ZERO) > 0) {
            compareToYesterday = todayAmount.subtract(yesterdayAmount)
                    .divide(yesterdayAmount, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
        } else {
            compareToYesterday = todayAmount.compareTo(BigDecimal.ZERO) > 0
                    ? new BigDecimal("100") : BigDecimal.ZERO;
        }

        return new SalesTodayResponse(todayAmount, todayCount, compareToYesterday);
    }

    @Override
    public PaymentsTodayResponse getPaymentsToday() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);

        List<PaymentRecordEntity> allPayments = paymentRecordRepository.findAll();
        List<PaymentRecordEntity> todayPayments = allPayments.stream()
                .filter(p -> p.getPaymentDate() != null
                        && !p.getPaymentDate().isBefore(todayStart)
                        && !p.getPaymentDate().isAfter(todayEnd))
                .collect(Collectors.toList());

        BigDecimal totalAmount = todayPayments.stream()
                .map(p -> p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new PaymentsTodayResponse(totalAmount, todayPayments.size());
    }

    @Override
    public NewCreditResponse getNewCredit() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);

        List<SalesCreditApplicationEntity> allApps = salesCreditApplicationRepository.findAll();
        List<SalesCreditApplicationEntity> todayApps = allApps.stream()
                .filter(a -> a.getCreatedAt() != null
                        && !a.getCreatedAt().isBefore(todayStart)
                        && !a.getCreatedAt().isAfter(todayEnd))
                .collect(Collectors.toList());

        BigDecimal totalCredit = todayApps.stream()
                .map(a -> a.getCreditAmount() != null ? a.getCreditAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new NewCreditResponse(totalCredit, todayApps.size());
    }

    @Override
    public InventoryCapitalResponse getInventoryCapital() {
        // Calculate total inventory value: sum of quantity * unit_price for all batches
        List<InventoryBatchEntity> allBatches = inventoryBatchRepository.findAll();

        BigDecimal totalInventoryValue = BigDecimal.ZERO;
        for (InventoryBatchEntity batch : allBatches) {
            if (batch.getQuantity() != null && batch.getUnitPrice() != null) {
                totalInventoryValue = totalInventoryValue.add(
                        batch.getQuantity().multiply(batch.getUnitPrice()));
            }
        }

        // Get system rules for inventory capital thresholds
        BigDecimal warningThreshold = getSystemRuleValue(RULE_INVENTORY_CAPITAL_WARNING, DEFAULT_INVENTORY_WARNING);
        BigDecimal lockThreshold = getSystemRuleValue(RULE_INVENTORY_CAPITAL_LOCK, DEFAULT_INVENTORY_LOCK);

        // Calculate working capital proxy: total payables (unpaid balance)
        List<AccountsPayableEntity> payables = accountsPayableRepository.findAll();
        BigDecimal workingCapital = payables.stream()
                .map(p -> p.getBalance() != null ? p.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate ratio
        BigDecimal ratio;
        String warningLevel;
        if (workingCapital.compareTo(BigDecimal.ZERO) > 0) {
            ratio = totalInventoryValue.divide(workingCapital, 4, RoundingMode.HALF_UP);
        } else if (totalInventoryValue.compareTo(BigDecimal.ZERO) > 0) {
            ratio = BigDecimal.ONE; // 100% if no working capital but inventory exists
        } else {
            ratio = BigDecimal.ZERO;
        }

        // Determine warning level
        if (ratio.compareTo(lockThreshold) >= 0) {
            warningLevel = "LOCK";
            log.warn("Inventory capital ratio {} exceeds LOCK threshold {}, triggering inventory capital lock", ratio, lockThreshold);
        } else if (ratio.compareTo(warningThreshold) >= 0) {
            warningLevel = "WARNING";
            log.warn("Inventory capital ratio {} exceeds WARNING threshold {}", ratio, warningThreshold);
        } else {
            warningLevel = "NORMAL";
        }

        return new InventoryCapitalResponse(totalInventoryValue, ratio, warningLevel);
    }

    @Override
    public CreditRatioResponse getCreditRatio() {
        // Calculate: total credit / total sales for current month
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = LocalDate.now().atTime(LocalTime.MAX);

        List<SalesOrderEntity> monthOrders = salesOrderRepository.findByCreatedAtBetween(monthStart, monthEnd);

        BigDecimal totalSales = monthOrders.stream()
                .map(o -> o.getFinalAmount() != null ? o.getFinalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCredit = monthOrders.stream()
                .filter(o -> o.getIsCredit() != null && o.getIsCredit())
                .map(o -> o.getFinalAmount() != null ? o.getFinalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal creditRatio;
        if (totalSales.compareTo(BigDecimal.ZERO) > 0) {
            creditRatio = totalCredit.divide(totalSales, 4, RoundingMode.HALF_UP);
        } else {
            creditRatio = BigDecimal.ZERO;
        }

        BigDecimal warningThreshold = getSystemRuleValue(RULE_CREDIT_RATIO_WARNING, DEFAULT_CREDIT_RATIO_WARNING);

        String warningLevel;
        String suggestion;
        if (creditRatio.compareTo(warningThreshold) > 0) {
            warningLevel = "WARNING";
            suggestion = "赊销占比超过" + warningThreshold.multiply(new BigDecimal("100")).intValue()
                    + "%，请注意风险";
        } else {
            warningLevel = "NORMAL";
            suggestion = "赊销占比正常";
        }

        return new CreditRatioResponse(creditRatio, warningLevel, suggestion);
    }

    @Override
    public List<SalesmanRankingResponse> getSalesmanRanking() {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = LocalDate.now().atTime(LocalTime.MAX);

        List<SalesOrderEntity> monthOrders = salesOrderRepository.findByCreatedAtBetween(monthStart, monthEnd);

        // Group by salesPerson
        Map<String, List<SalesOrderEntity>> bySalesperson = monthOrders.stream()
                .filter(o -> o.getSalesPerson() != null)
                .collect(Collectors.groupingBy(SalesOrderEntity::getSalesPerson,
                        LinkedHashMap::new, Collectors.toList()));

        // Get payment data for the month
        List<PaymentRecordEntity> allPayments = paymentRecordRepository.findAll();
        List<PaymentRecordEntity> monthPayments = allPayments.stream()
                .filter(p -> p.getPaymentDate() != null
                        && !p.getPaymentDate().isBefore(monthStart)
                        && !p.getPaymentDate().isAfter(monthEnd))
                .collect(Collectors.toList());

        List<SalesmanRankingResponse> rankings = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<String, List<SalesOrderEntity>> entry : bySalesperson.entrySet()) {
            String salesPerson = entry.getKey();
            List<SalesOrderEntity> orders = entry.getValue();

            BigDecimal salesAmount = orders.stream()
                    .map(o -> o.getFinalAmount() != null ? o.getFinalAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal creditAmount = orders.stream()
                    .filter(o -> o.getIsCredit() != null && o.getIsCredit())
                    .map(o -> o.getFinalAmount() != null ? o.getFinalAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Payment amount: from payments received for this salesperson's orders
            // We approximate by looking at payment records within the month
            BigDecimal paymentAmount = BigDecimal.ZERO;
            // For simplicity, payment = sales - credit (approximation)
            paymentAmount = salesAmount.subtract(creditAmount);

            // Get region from KPI snapshots
            String region = "";
            List<BusinessKpiSnapshotEntity> kpiSnapshots = businessKpiSnapshotRepository.findBySalesPerson(salesPerson);
            if (!kpiSnapshots.isEmpty() && kpiSnapshots.get(0).getRegion() != null) {
                region = kpiSnapshots.get(0).getRegion();
            }

            SalesmanRankingResponse r = new SalesmanRankingResponse();
            r.setSalesPerson(salesPerson);
            r.setSalesAmount(salesAmount);
            r.setPaymentAmount(paymentAmount);
            r.setCreditAmount(creditAmount);
            r.setRank(rank++);
            r.setRegion(region);
            rankings.add(r);
        }

        // Sort by sales amount descending
        rankings.sort(Comparator.comparing(SalesmanRankingResponse::getSalesAmount,
                Comparator.nullsLast(Comparator.reverseOrder())));

        // Re-assign ranks after sorting
        for (int i = 0; i < rankings.size(); i++) {
            rankings.get(i).setRank(i + 1);
        }

        return rankings;
    }

    @Override
    public OverdueRiskResponse getOverdueRisk() {
        // Find overdue receivables
        LocalDate today = LocalDate.now();
        List<CustomerReceivableEntity> overdueReceivables = customerReceivableRepository.findByDueDateBefore(today)
                .stream()
                .filter(r -> !"PAID".equals(r.getStatus()) && !"SETTLED".equals(r.getStatus()))
                .collect(Collectors.toList());

        int overdueCount = overdueReceivables.size();
        BigDecimal overdueAmount = overdueReceivables.stream()
                .map(r -> r.getBalance() != null ? r.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Top overdue customers
        Map<Long, BigDecimal> customerOverdueMap = new LinkedHashMap<>();
        for (CustomerReceivableEntity r : overdueReceivables) {
            customerOverdueMap.merge(r.getCustomerId(),
                    r.getBalance() != null ? r.getBalance() : BigDecimal.ZERO,
                    BigDecimal::add);
        }

        List<String> topOverdueCustomers = customerOverdueMap.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .limit(5)
                .map(entry -> {
                    Optional<CustomerEntity> customer = customerRepository.findById(entry.getKey());
                    return customer.map(c -> c.getName() + " (" + entry.getValue() + ")")
                            .orElse("客户#" + entry.getKey() + " (" + entry.getValue() + ")");
                })
                .collect(Collectors.toList());

        // Bad debt rate
        BigDecimal badDebtRate = calculateBadDebtRate();

        return new OverdueRiskResponse(overdueCount, overdueAmount, badDebtRate, topOverdueCustomers);
    }

    @Override
    public BadDebtRateResponse getBadDebtRate() {
        BigDecimal badDebtRate = calculateBadDebtRate();
        BigDecimal targetRate = getSystemRuleValue(RULE_BAD_DEBT_RATE_THRESHOLD, DEFAULT_BAD_DEBT_THRESHOLD);

        String warningLevel;
        if (badDebtRate.compareTo(targetRate) > 0) {
            warningLevel = "WARNING";
        } else {
            warningLevel = "NORMAL";
        }

        return new BadDebtRateResponse(badDebtRate, targetRate, warningLevel);
    }

    private BigDecimal calculateBadDebtRate() {
        // Bad debt = overdue > 90 days amount
        LocalDate ninetyDaysAgo = LocalDate.now().minusDays(OVERDUE_90_DAYS);
        List<CustomerReceivableEntity> allReceivables = customerReceivableRepository.findAll();

        BigDecimal overdue90Amount = allReceivables.stream()
                .filter(r -> r.getDueDate() != null && r.getDueDate().isBefore(ninetyDaysAgo))
                .filter(r -> !"PAID".equals(r.getStatus()) && !"SETTLED".equals(r.getStatus()))
                .map(r -> r.getBalance() != null ? r.getBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Total receivables
        BigDecimal totalReceivables = allReceivables.stream()
                .map(r -> r.getAmount() != null ? r.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalReceivables.compareTo(BigDecimal.ZERO) > 0) {
            return overdue90Amount.divide(totalReceivables, 4, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    @Override
    public List<RegionDrilldownResponse> getRegionDrilldown() {
        // Sales by region - current week vs last week
        LocalDate today = LocalDate.now();
        LocalDate thisWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate lastWeekStart = thisWeekStart.minusWeeks(1);
        LocalDate lastWeekEnd = thisWeekStart.minusDays(1);

        // Get KPI snapshots for current week and last week
        List<BusinessKpiSnapshotEntity> allSnapshots = businessKpiSnapshotRepository.findAll();

        // Group snapshots by region
        Map<String, List<BusinessKpiSnapshotEntity>> byRegion = allSnapshots.stream()
                .filter(s -> s.getRegion() != null)
                .collect(Collectors.groupingBy(BusinessKpiSnapshotEntity::getRegion));

        // Check for 3 consecutive weeks of negative growth
        LocalDate threeWeeksAgo = thisWeekStart.minusWeeks(2);

        List<RegionDrilldownResponse> results = new ArrayList<>();
        for (Map.Entry<String, List<BusinessKpiSnapshotEntity>> entry : byRegion.entrySet()) {
            String region = entry.getKey();
            List<BusinessKpiSnapshotEntity> snapshots = entry.getValue();

            // Current week sales
            BigDecimal thisWeekSales = snapshots.stream()
                    .filter(s -> s.getSnapshotDate() != null
                            && !s.getSnapshotDate().isBefore(thisWeekStart)
                            && !s.getSnapshotDate().isAfter(today))
                    .map(s -> s.getSalesAmount() != null ? s.getSalesAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Last week sales
            BigDecimal lastWeekSales = snapshots.stream()
                    .filter(s -> s.getSnapshotDate() != null
                            && !s.getSnapshotDate().isBefore(lastWeekStart)
                            && !s.getSnapshotDate().isAfter(lastWeekEnd))
                    .map(s -> s.getSalesAmount() != null ? s.getSalesAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Growth rate
            BigDecimal growthRate;
            if (lastWeekSales.compareTo(BigDecimal.ZERO) > 0) {
                growthRate = thisWeekSales.subtract(lastWeekSales)
                        .divide(lastWeekSales, 4, RoundingMode.HALF_UP);
            } else if (thisWeekSales.compareTo(BigDecimal.ZERO) > 0) {
                growthRate = BigDecimal.ONE;
            } else {
                growthRate = BigDecimal.ZERO;
            }

            // Check 3 consecutive weeks negative growth (isRed)
            boolean isRed = checkConsecutiveNegativeGrowth(snapshots, today, 3);

            RegionDrilldownResponse response = new RegionDrilldownResponse();
            response.setRegion(region);
            response.setSalesAmount(thisWeekSales);
            response.setLastWeekAmount(lastWeekSales);
            response.setGrowthRate(growthRate);
            response.setIsRed(isRed);
            results.add(response);
        }

        // Sort by sales amount descending
        results.sort(Comparator.comparing(RegionDrilldownResponse::getSalesAmount,
                Comparator.nullsLast(Comparator.reverseOrder())));

        return results;
    }

    private boolean checkConsecutiveNegativeGrowth(List<BusinessKpiSnapshotEntity> snapshots, LocalDate today, int weeks) {
        // Group sales by week and check for consecutive negative growth
        List<BigDecimal> weeklySales = new ArrayList<>();
        for (int i = weeks - 1; i >= 0; i--) {
            LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(i);
            LocalDate weekEnd = weekStart.plusDays(6);

            BigDecimal weekTotal = snapshots.stream()
                    .filter(s -> s.getSnapshotDate() != null
                            && !s.getSnapshotDate().isBefore(weekStart)
                            && !s.getSnapshotDate().isAfter(weekEnd))
                    .map(s -> s.getSalesAmount() != null ? s.getSalesAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            weeklySales.add(weekTotal);
        }

        // Check if all consecutive weeks show negative growth
        for (int i = 1; i < weeklySales.size(); i++) {
            BigDecimal prev = weeklySales.get(i - 1);
            BigDecimal curr = weeklySales.get(i);
            if (prev.compareTo(BigDecimal.ZERO) == 0 || curr.compareTo(prev) >= 0) {
                return false;
            }
        }
        return weeklySales.size() >= 2;
    }

    @Override
    public PesticideComplianceResponse getPesticideCompliance() {
        List<PesticideTraceRecordEntity> allRecords = pesticideTraceRecordRepository.findAll();

        int totalRecords = allRecords.size();
        int missingRecords = 0;
        List<String> anomalies = new ArrayList<>();

        // Check for missing signatures
        long missingSignature = allRecords.stream()
                .filter(r -> r.getSignature() == null || r.getSignature().isBlank())
                .count();
        if (missingSignature > 0) {
            missingRecords += (int) missingSignature;
            anomalies.add("签名缺失: " + missingSignature + " 条记录");
        }

        // Check for missing archive (old records > 2 years not archived)
        LocalDate twoYearsAgo = LocalDate.now().minusYears(2);
        long unarchived = allRecords.stream()
                .filter(r -> r.getSaleDate() != null && r.getSaleDate().isBefore(twoYearsAgo))
                .filter(r -> r.getArchived() == null || !r.getArchived())
                .count();
        if (unarchived > 0) {
            anomalies.add("未归档旧记录: " + unarchived + " 条记录(超过2年)");
        }

        // Check for missing id_number AND cooperative_code
        long missingIdentity = allRecords.stream()
                .filter(r -> (r.getIdNumber() == null || r.getIdNumber().isBlank())
                        && (r.getCooperativeCode() == null || r.getCooperativeCode().isBlank()))
                .count();
        if (missingIdentity > 0) {
            missingRecords += (int) missingIdentity;
            anomalies.add("身份信息缺失: " + missingIdentity + " 条记录(身份证号和合作社编号至少需要一个)");
        }

        // 农药流向记录缺失显示合规异常
        // Check for pesticide flow records without trace
        long missingFlowRecords = allRecords.stream()
                .filter(r -> r.getToxicityLevel() != null && !"NONE".equals(r.getToxicityLevel()))
                .filter(r -> r.getQuantity() == null || r.getQuantity().compareTo(BigDecimal.ZERO) <= 0)
                .count();
        if (missingFlowRecords > 0) {
            anomalies.add("农药流向记录缺失: " + missingFlowRecords + " 条记录");
        }

        boolean compliant = anomalies.isEmpty();

        return new PesticideComplianceResponse(totalRecords, missingRecords, compliant, anomalies);
    }

    private BigDecimal getSystemRuleValue(String ruleKey, BigDecimal defaultValue) {
        try {
            Optional<SystemRuleEntity> rule = systemRuleRepository.findByRuleKey(ruleKey);
            if (rule.isPresent() && rule.get().getRuleValue() != null) {
                return new BigDecimal(rule.get().getRuleValue());
            }
        } catch (Exception e) {
            log.warn("Failed to read system rule {}: {}", ruleKey, e.getMessage());
        }
        return defaultValue;
    }
}
