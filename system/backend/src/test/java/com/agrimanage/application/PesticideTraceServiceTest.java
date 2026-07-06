package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.PesticideTraceRecordEntity;
import com.agrimanage.infrastructure.persistence.repository.PesticideTraceRecordRepository;
import com.agrimanage.interfaces.dto.PesticideTraceResponse;
import com.agrimanage.interfaces.service.PesticideTraceService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Transactional
class PesticideTraceServiceTest extends BaseServiceTest {

    @Autowired
    private PesticideTraceService pesticideTraceService;

    @Autowired
    private PesticideTraceRecordRepository pesticideTraceRecordRepository;

    @Test
    @DisplayName("农药流向查询 - 支持批次号和客户名称模糊查询")
    void searchByBatchNoOrCustomerName() {
        PesticideTraceRecordEntity record = new PesticideTraceRecordEntity();
        record.setBatchNo("BATCH-PES-QUERY-001");
        record.setProductId(testProduct.getId());
        record.setSaleDate(LocalDate.now());
        record.setCustomerId(testCustomer.getId());
        record.setCustomerName("绿丰合作社查询测试");
        record.setCooperativeCode("COOP-QUERY-001");
        record.setPurchasePurpose("水稻虫害防治");
        record.setQuantity(new BigDecimal("12"));
        record.setSalesPerson("sales01");
        record.setToxicityLevel("HIGH");
        record.setSignature("张三实名签收");
        record.setArchived(false);
        record.setCreatedAt(LocalDateTime.now());
        pesticideTraceRecordRepository.save(record);

        List<PesticideTraceResponse> byBatch = pesticideTraceService.search("QUERY-001");
        List<PesticideTraceResponse> byCustomer = pesticideTraceService.search("绿丰合作社");

        assertTrue(byBatch.stream().anyMatch(r -> "BATCH-PES-QUERY-001".equals(r.getBatchNo())));
        assertEquals("绿丰合作社查询测试", byCustomer.get(0).getCustomerName());
    }
}
