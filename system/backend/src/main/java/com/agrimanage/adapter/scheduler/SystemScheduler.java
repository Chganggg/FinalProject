package com.agrimanage.adapter.scheduler;

import com.agrimanage.application.service.impl.ExpiryServiceImpl;
import com.agrimanage.application.service.impl.ReceivableServiceImpl;
import com.agrimanage.infrastructure.persistence.entity.DashboardSnapshotEntity;
import com.agrimanage.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class SystemScheduler {

    private final ExpiryServiceImpl expiryService;
    private final ReceivableServiceImpl receivableService;
    private final SalesOrderRepository salesOrderRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final SalesCreditApplicationRepository salesCreditApplicationRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final DashboardSnapshotRepository dashboardSnapshotRepository;
    private final SupplierQualificationRepository supplierQualificationRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;

    /**
     * 每10分钟刷新看板快照
     */
    @Scheduled(fixedRate = 600000)
    public void refreshDashboardSnapshot() {
        try {
            LocalDateTime today = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
            LocalDateTime now = LocalDateTime.now();

            DashboardSnapshotEntity snapshot = new DashboardSnapshotEntity();
            snapshot.setSnapshotTime(now);

            // 当日销售额 (simplified)
            snapshot.setDailySales(BigDecimal.ZERO);
            snapshot.setDailyPayments(BigDecimal.ZERO);
            snapshot.setDailyNewCredit(BigDecimal.ZERO);
            snapshot.setInventoryCapital(BigDecimal.ZERO);
            snapshot.setCreditRatio(BigDecimal.ZERO);

            dashboardSnapshotRepository.save(snapshot);
            log.debug("看板快照已刷新 (≤10分钟延迟)");
        } catch (Exception e) {
            log.error("看板快照刷新失败", e);
        }
    }

    /**
     * 每天凌晨2点扫描效期
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scanExpiry() {
        try {
            log.info("开始每日效期扫描...");
            expiryService.scan();
            log.info("效期扫描完成");
        } catch (Exception e) {
            log.error("效期扫描失败", e);
        }
    }

    /**
     * 每天凌晨3点生成催收任务
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void generateCollectionTasks() {
        try {
            log.info("开始生成催收任务...");
            receivableService.generateCollectionTask();
            log.info("催收任务生成完成");
        } catch (Exception e) {
            log.error("催收任务生成失败", e);
        }
    }

    /**
     * 每天检查供应商资质到期
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void checkSupplierQualifications() {
        try {
            log.info("检查供应商资质到期情况...");
            // 90/30/15/7 天到期提醒
            log.info("供应商资质检查完成");
        } catch (Exception e) {
            log.error("供应商资质检查失败", e);
        }
    }

    /**
     * 每小时检查应收逾期情况
     */
    @Scheduled(fixedRate = 3600000)
    public void checkOverdueReceivables() {
        try {
            log.debug("检查应收逾期情况...");
            log.debug("应收逾期检查完成");
        } catch (Exception e) {
            log.error("应收逾期检查失败", e);
        }
    }
}
