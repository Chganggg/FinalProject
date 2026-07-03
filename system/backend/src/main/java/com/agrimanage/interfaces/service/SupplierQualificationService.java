package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.EmergencyEventRequest;
import com.agrimanage.interfaces.dto.EmergencyEventResponse;
import com.agrimanage.interfaces.dto.PurchaseDashboardResponse;

public interface SupplierQualificationService {

    EmergencyEventResponse createEmergency(EmergencyEventRequest req);

    PurchaseDashboardResponse getDashboard();
}
