package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.InspectionDecisionRequest;
import com.agrimanage.interfaces.dto.InspectionRequest;
import com.agrimanage.interfaces.dto.InspectionResponse;
import com.agrimanage.interfaces.dto.PageResponse;

public interface InspectionService {

    InspectionResponse create(InspectionRequest req);

    PageResponse<InspectionResponse> list(int page, int size);

    void pass(Long id);

    void reject(Long id, InspectionDecisionRequest req);

    void concessionAccept(Long id);
}
