package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateLocationRequest;
import com.agrimanage.interfaces.dto.CreateWarehouseRequest;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.dto.UpdateLocationRequest;
import com.agrimanage.interfaces.dto.WarehouseResponse;
import com.agrimanage.interfaces.rest.WarehouseApi;
import com.agrimanage.interfaces.service.WarehouseService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WarehouseController implements WarehouseApi {
    private final WarehouseService warehouseService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<List<WarehouseResponse>> list() {
        return ApiResult.ok(warehouseService.listAll());
    }

    @Override
    public ApiResult<WarehouseResponse> create(Object request) {
        return ApiResult.ok(warehouseService.create((CreateWarehouseRequest) request));
    }

    @Override
    public ApiResult<List<LocationResponse>> getLocations(Long id) {
        return ApiResult.ok(warehouseService.getLocations(id));
    }

    @Override
    public ApiResult<LocationResponse> createLocation(Long id, Object request) {
        return ApiResult.ok(warehouseService.addLocation(id, (CreateLocationRequest) request));
    }

    @Override
    public ApiResult<LocationResponse> updateLocation(Long id, Object request) {
        return ApiResult.ok(warehouseService.updateLocation(id, (UpdateLocationRequest) request));
    }

    @Override
    public ApiResult<Void> setToxicityRule(Long id, Object request) {
        warehouseService.setToxicityRule(id, (ToxicityRuleRequest) request);
        return ApiResult.ok(null);
    }
}
