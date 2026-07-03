package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.DamageRequest;
import com.agrimanage.interfaces.dto.DamageResponse;
import com.agrimanage.interfaces.dto.DisposeRequest;
import com.agrimanage.interfaces.dto.PageResponse;

public interface DamageService {

    DamageResponse create(DamageRequest req);

    PageResponse<DamageResponse> list(int page, int size);

    DamageResponse getById(Long id);

    void dispose(Long id, DisposeRequest req);
}
