package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.WarehouseEntity;
import com.agrimanage.infrastructure.persistence.entity.WarehouseLocationEntity;
import com.agrimanage.infrastructure.persistence.repository.WarehouseLocationRepository;
import com.agrimanage.infrastructure.persistence.repository.WarehouseRepository;
import com.agrimanage.interfaces.dto.CreateLocationRequest;
import com.agrimanage.interfaces.dto.CreateWarehouseRequest;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.UpdateLocationRequest;
import com.agrimanage.interfaces.dto.WarehouseResponse;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.service.WarehouseService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WarehouseServiceImpl implements WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final WarehouseLocationRepository locationRepository;
    private final AuditService auditService;

    @Override
    public List<WarehouseResponse> listAll() {
        return warehouseRepository.findAll().stream()
                .map(this::toWarehouseResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public WarehouseResponse create(CreateWarehouseRequest req) {
        warehouseRepository.findByCode(req.getCode()).ifPresent(w -> {
            throw new BusinessException(409, "仓库编码已存在: " + req.getCode());
        });

        WarehouseEntity warehouse = new WarehouseEntity();
        warehouse.setName(req.getName());
        warehouse.setCode(req.getCode());
        warehouse.setAddress(req.getAddress());
        warehouse.setManager(req.getManager());
        warehouse.setPhone(req.getPhone());
        warehouse.setCreatedAt(LocalDateTime.now());
        warehouseRepository.save(warehouse);

        auditService.logCreate(getCurrentUsername(), "WAREHOUSE", String.valueOf(warehouse.getId()),
                "创建仓库: " + warehouse.getName());

        return toWarehouseResponse(warehouse);
    }

    @Override
    public List<LocationResponse> getLocations(Long warehouseId) {
        warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> BusinessException.notFound("仓库", warehouseId));

        List<WarehouseLocationEntity> locations =
                locationRepository.findByWarehouseId(warehouseId);

        return locations.stream().map(loc -> {
            LocationResponse resp = new LocationResponse();
            resp.setId(loc.getId());
            resp.setWarehouseId(loc.getWarehouseId());
            resp.setWarehouseName(getWarehouseName(loc.getWarehouseId()));
            resp.setLocationCode(loc.getLocationCode());
            resp.setLocationType(loc.getLocationType());
            resp.setAllowedToxicityLevel(loc.getAllowedToxicityLevel());
            resp.setCapacity(loc.getCapacity());
            resp.setCurrentOccupancy(loc.getCurrentOccupancy());
            resp.setIsActive(loc.getIsActive());
            return resp;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LocationResponse addLocation(Long warehouseId, CreateLocationRequest req) {
        WarehouseEntity warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> BusinessException.notFound("仓库", warehouseId));

        locationRepository.findByLocationCode(req.getLocationCode()).ifPresent(l -> {
            throw new BusinessException(409, "库位编码已存在: " + req.getLocationCode());
        });

        WarehouseLocationEntity location = new WarehouseLocationEntity();
        location.setWarehouseId(warehouseId);
        location.setLocationCode(req.getLocationCode());
        location.setLocationType(req.getLocationType());
        location.setAllowedToxicityLevel(req.getAllowedToxicityLevel());
        location.setCapacity(req.getCapacity());
        location.setCurrentOccupancy(BigDecimal.ZERO);
        location.setIsActive(true);
        location.setCreatedAt(LocalDateTime.now());
        locationRepository.save(location);

        auditService.logCreate(getCurrentUsername(), "WAREHOUSE_LOCATION",
                String.valueOf(location.getId()),
                "添加库位: " + location.getLocationCode());

        LocationResponse resp = new LocationResponse();
        resp.setId(location.getId());
        resp.setWarehouseId(warehouseId);
        resp.setWarehouseName(warehouse.getName());
        resp.setLocationCode(location.getLocationCode());
        resp.setLocationType(location.getLocationType());
        resp.setAllowedToxicityLevel(location.getAllowedToxicityLevel());
        resp.setCapacity(location.getCapacity());
        resp.setCurrentOccupancy(location.getCurrentOccupancy());
        resp.setIsActive(location.getIsActive());
        return resp;
    }

    @Override
    @Transactional
    public LocationResponse updateLocation(Long locationId, UpdateLocationRequest req) {
        WarehouseLocationEntity location = locationRepository.findById(locationId)
                .orElseThrow(() -> BusinessException.notFound("库位", locationId));

        if (req.getLocationCode() != null) location.setLocationCode(req.getLocationCode());
        if (req.getLocationType() != null) location.setLocationType(req.getLocationType());
        if (req.getAllowedToxicityLevel() != null) location.setAllowedToxicityLevel(req.getAllowedToxicityLevel());
        if (req.getCapacity() != null) location.setCapacity(req.getCapacity());
        if (req.getIsActive() != null) location.setIsActive(req.getIsActive());
        locationRepository.save(location);

        auditService.logUpdate(getCurrentUsername(), "WAREHOUSE_LOCATION",
                String.valueOf(locationId),
                "更新库位: " + location.getLocationCode());

        LocationResponse resp = new LocationResponse();
        resp.setId(location.getId());
        resp.setWarehouseId(location.getWarehouseId());
        resp.setWarehouseName(getWarehouseName(location.getWarehouseId()));
        resp.setLocationCode(location.getLocationCode());
        resp.setLocationType(location.getLocationType());
        resp.setAllowedToxicityLevel(location.getAllowedToxicityLevel());
        resp.setCapacity(location.getCapacity());
        resp.setCurrentOccupancy(location.getCurrentOccupancy());
        resp.setIsActive(location.getIsActive());
        return resp;
    }

    @Override
    @Transactional
    public void setToxicityRule(Long locationId, ToxicityRuleRequest req) {
        WarehouseLocationEntity location = locationRepository.findById(locationId)
                .orElseThrow(() -> BusinessException.notFound("库位", locationId));

        location.setAllowedToxicityLevel(req.getToxicityLevel());
        locationRepository.save(location);

        auditService.logUpdate(getCurrentUsername(), "WAREHOUSE_LOCATION",
                String.valueOf(locationId),
                "设置毒性规则: " + req.getToxicityLevel());
    }

    // --- private helpers ---

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private String getWarehouseName(Long warehouseId) {
        if (warehouseId == null) return null;
        return warehouseRepository.findById(warehouseId)
                .map(WarehouseEntity::getName)
                .orElse(null);
    }

    private WarehouseResponse toWarehouseResponse(WarehouseEntity warehouse) {
        WarehouseResponse resp = new WarehouseResponse();
        resp.setId(warehouse.getId());
        resp.setName(warehouse.getName());
        resp.setCode(warehouse.getCode());
        resp.setAddress(warehouse.getAddress());
        resp.setManager(warehouse.getManager());
        resp.setPhone(warehouse.getPhone());
        resp.setCreatedAt(warehouse.getCreatedAt());
        return resp;
    }
}
