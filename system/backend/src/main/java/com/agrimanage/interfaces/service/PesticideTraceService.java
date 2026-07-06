package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.ComplianceCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PesticideTraceRequest;
import com.agrimanage.interfaces.dto.PesticideTraceResponse;
import java.util.List;

public interface PesticideTraceService {

    PesticideTraceResponse create(PesticideTraceRequest req);

    PageResponse<PesticideTraceResponse> list(int page, int size);

    PesticideTraceResponse getById(Long id);

    List<PesticideTraceResponse> getByBatch(String batchNo);

    List<PesticideTraceResponse> getByCustomer(Long customerId);

    List<PesticideTraceResponse> search(String keyword);

    void sign(Long id);

    void archive(Long id);

    ComplianceCheckResponse checkCompliance();

    void export();

    void auditReport();
}
