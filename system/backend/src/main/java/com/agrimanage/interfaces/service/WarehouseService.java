package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CreateLocationRequest;
import com.agrimanage.interfaces.dto.CreateWarehouseRequest;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.dto.UpdateLocationRequest;
import com.agrimanage.interfaces.dto.WarehouseResponse;
import java.util.List;

public interface WarehouseService {

    List<WarehouseResponse> listAll();

    WarehouseResponse create(CreateWarehouseRequest req);

    List<LocationResponse> getLocations(Long warehouseId);

    LocationResponse addLocation(Long warehouseId, CreateLocationRequest req);

    LocationResponse updateLocation(Long locationId, UpdateLocationRequest req);

    void setToxicityRule(Long locationId, ToxicityRuleRequest req);
}
