package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.ToxicityValidationResponse;
import java.util.List;

public interface LocationService {

    List<LocationResponse> getAvailableForProduct(Long productId);

    ToxicityValidationResponse validateToxicity(Long locationId, String toxicityLevel);
}
