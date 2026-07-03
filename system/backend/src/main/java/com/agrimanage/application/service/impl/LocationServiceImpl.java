package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.WarehouseLocationEntity;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.WarehouseLocationRepository;
import com.agrimanage.interfaces.dto.ToxicityValidationResponse;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.service.LocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {

    private static final Set<String> HIGH_EXTREME_REQUIRED_TYPES = Set.of("ISOLATED", "DUAL_LOCK");

    private final WarehouseLocationRepository locationRepository;
    private final ProductRepository productRepository;

    @Override
    public List<LocationResponse> getAvailableForProduct(Long productId) {
        log.info("Finding available locations for product {}", productId);

        // Get product toxicity level
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> BusinessException.notFound("产品", productId));

        String toxicityLevel = product.getToxicityLevel() != null
                ? product.getToxicityLevel() : "NONE";

        List<WarehouseLocationEntity> allLocations = locationRepository.findAll();

        // Filter locations:
        // 1. Match allowed toxicity level
        // 2. For HIGH/EXTREME products: only ISOLATED/DUAL_LOCK locations
        // 3. Check occupancy < capacity
        List<WarehouseLocationEntity> available = allLocations.stream()
                .filter(loc -> loc.getIsActive() == null || loc.getIsActive())
                .filter(loc -> {
                    // For HIGH/EXTREME products: only ISOLATED or DUAL_LOCK locations
                    if ("HIGH".equals(toxicityLevel) || "EXTREME".equals(toxicityLevel)) {
                        return loc.getLocationType() != null
                                && HIGH_EXTREME_REQUIRED_TYPES.contains(loc.getLocationType().toUpperCase());
                    }
                    return true;
                })
                .filter(loc -> {
                    // Check that the allowed toxicity level covers this product
                    if (loc.getAllowedToxicityLevel() == null) {
                        return true; // No restriction
                    }
                    // Simple hierarchy: location allows >= product level
                    return toxicityLevelAllowed(loc.getAllowedToxicityLevel(), toxicityLevel);
                })
                .filter(loc -> {
                    // Occupancy < capacity
                    BigDecimal occupancy = loc.getCurrentOccupancy() != null
                            ? loc.getCurrentOccupancy() : BigDecimal.ZERO;
                    BigDecimal capacity = loc.getCapacity() != null
                            ? loc.getCapacity() : BigDecimal.ZERO;
                    return capacity.compareTo(BigDecimal.ZERO) == 0
                            || occupancy.compareTo(capacity) < 0;
                })
                .collect(Collectors.toList());

        return available.stream().map(this::toLocationResponse).collect(Collectors.toList());
    }

    @Override
    public ToxicityValidationResponse validateToxicity(Long locationId, String toxicityLevel) {
        log.info("Validating toxicity for location {}: product level={}", locationId, toxicityLevel);

        WarehouseLocationEntity location = locationRepository.findById(locationId)
                .orElseThrow(() -> BusinessException.notFound("库位", locationId));

        boolean valid = true;
        String message = "毒性等级匹配";

        // Check if location type allows the toxicity level
        if ("HIGH".equals(toxicityLevel) || "EXTREME".equals(toxicityLevel)) {
            if (location.getLocationType() == null
                    || !HIGH_EXTREME_REQUIRED_TYPES.contains(location.getLocationType().toUpperCase())) {
                valid = false;
                message = "高毒/剧毒产品必须存放在隔离库或双锁库位";
            }
        }

        // Check allowed toxicity level of the location
        if (valid && location.getAllowedToxicityLevel() != null) {
            if (!toxicityLevelAllowed(location.getAllowedToxicityLevel(), toxicityLevel)) {
                valid = false;
                message = "库位允许的毒性等级(" + location.getAllowedToxicityLevel()
                        + ")不匹配产品毒性等级(" + toxicityLevel + ")";
            }
        }

        ToxicityValidationResponse response = new ToxicityValidationResponse();
        response.setValid(valid);
        response.setMessage(message);
        response.setLocationType(location.getLocationType());
        response.setAllowedLevel(location.getAllowedToxicityLevel());

        log.info("Toxicity validation result: valid={}, message={}", valid, message);
        return response;
    }

    /**
     * Check if location's allowed toxicity level covers the product's toxicity level.
     * Hierarchy: NONE < LOW < MODERATE < HIGH < EXTREME
     * If location allows HIGH, it can store HIGH and below.
     */
    private boolean toxicityLevelAllowed(String locationAllowedLevel, String productToxicityLevel) {
        int locationRank = toxicityRank(locationAllowedLevel);
        int productRank = toxicityRank(productToxicityLevel);
        return locationRank >= productRank;
    }

    private int toxicityRank(String level) {
        if (level == null) return 0;
        return switch (level.toUpperCase()) {
            case "EXTREME" -> 4;
            case "HIGH" -> 3;
            case "MODERATE" -> 2;
            case "LOW" -> 1;
            case "NONE" -> 0;
            default -> 0;
        };
    }

    private LocationResponse toLocationResponse(WarehouseLocationEntity entity) {
        LocationResponse response = new LocationResponse();
        response.setId(entity.getId());
        response.setWarehouseId(entity.getWarehouseId());
        response.setLocationCode(entity.getLocationCode());
        response.setLocationType(entity.getLocationType());
        response.setAllowedToxicityLevel(entity.getAllowedToxicityLevel());
        response.setCapacity(entity.getCapacity());
        response.setCurrentOccupancy(entity.getCurrentOccupancy());
        response.setIsActive(entity.getIsActive());
        return response;
    }
}
