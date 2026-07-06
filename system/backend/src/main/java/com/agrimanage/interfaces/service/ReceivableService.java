package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.FreezeCreditRequest;
import com.agrimanage.interfaces.dto.ReceivableAgingResponse;
import com.agrimanage.interfaces.dto.ReceivableResponse;
import java.util.List;

public interface ReceivableService {

    List<ReceivableAgingResponse> getAging();

    List<ReceivableResponse> listAll();

    List<ReceivableResponse> getByCustomer(Long customerId);

    void freezeCredit(FreezeCreditRequest req);

    void generateCollectionTask();
}
