package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CreateSupplierRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.QualificationRequest;
import com.agrimanage.interfaces.dto.QualificationResponse;
import com.agrimanage.interfaces.dto.SupplierPriceResponse;
import com.agrimanage.interfaces.dto.SupplierResponse;
import com.agrimanage.interfaces.dto.SupplierScoreRequest;
import com.agrimanage.interfaces.dto.UpdateSupplierRequest;
import java.util.List;

public interface SupplierService {

    PageResponse<SupplierResponse> list(int page, int size);

    SupplierResponse create(CreateSupplierRequest req);

    SupplierResponse update(Long id, UpdateSupplierRequest req);

    SupplierResponse getById(Long id);

    List<QualificationResponse> getQualifications(Long id);

    void addQualification(Long id, QualificationRequest req);

    void addScore(Long id, SupplierScoreRequest req);

    List<SupplierPriceResponse> getPriceHistory(Long id);
}
