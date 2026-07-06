package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateLocationRequest;
import com.agrimanage.interfaces.dto.CreateWarehouseRequest;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.dto.UpdateLocationRequest;
import com.agrimanage.interfaces.dto.WarehouseResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/warehouses")
public interface WarehouseApi {

    @GetMapping
    ApiResult<List<WarehouseResponse>> list();

    @PostMapping
    ApiResult<WarehouseResponse> create(@Valid @RequestBody CreateWarehouseRequest request);

    @GetMapping("/{id}/locations")
    ApiResult<List<LocationResponse>> getLocations(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/locations")
    ApiResult<LocationResponse> createLocation(@PathVariable @NotNull Long id, @Valid @RequestBody CreateLocationRequest request);

    @PutMapping("/warehouse-locations/{id}")
    ApiResult<LocationResponse> updateLocation(@PathVariable @NotNull Long id, @Valid @RequestBody UpdateLocationRequest request);

    @PostMapping("/warehouse-locations/{id}/toxicity-rule")
    ApiResult<Void> setToxicityRule(@PathVariable @NotNull Long id, @Valid @RequestBody ToxicityRuleRequest request);
}
