package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.ToxicityValidationResponse;
import com.agrimanage.interfaces.rest.LocationApi;
import com.agrimanage.interfaces.service.LocationService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LocationController implements LocationApi {
    private final LocationService locationService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<List<LocationResponse>> listAvailable(Long productId) {
        return ApiResult.ok(locationService.getAvailableForProduct(productId));
    }

    @Override
    public ApiResult<ToxicityValidationResponse> validateToxicity(Map<String, Object> request) {
        Long locationId = toLong(request == null ? null : request.get("locationId"));
        String toxicityLevel = request == null || request.get("toxicityLevel") == null
                ? null
                : request.get("toxicityLevel").toString();
        return ApiResult.ok(locationService.validateToxicity(locationId, toxicityLevel));
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        return Long.parseLong(value.toString());
    }
}
