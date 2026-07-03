package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CreateSystemRuleRequest;
import com.agrimanage.interfaces.dto.SystemRuleResponse;
import com.agrimanage.interfaces.dto.UpdateSystemRuleRequest;
import java.util.List;

public interface SystemRuleService {

    List<SystemRuleResponse> listAll();

    SystemRuleResponse update(Long id, UpdateSystemRuleRequest req);

    SystemRuleResponse create(CreateSystemRuleRequest req);
}
