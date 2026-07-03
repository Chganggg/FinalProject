package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.ExpiryActionRequest;
import com.agrimanage.interfaces.dto.ExpiryWarningResponse;
import java.util.List;

public interface ExpiryService {

    void scan();

    List<ExpiryWarningResponse> getWarnings();

    void takeAction(Long batchId, ExpiryActionRequest req);
}
