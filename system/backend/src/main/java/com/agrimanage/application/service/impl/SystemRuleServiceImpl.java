package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.SystemRuleEntity;
import com.agrimanage.infrastructure.persistence.repository.SystemRuleRepository;
import com.agrimanage.interfaces.dto.CreateSystemRuleRequest;
import com.agrimanage.interfaces.dto.SystemRuleResponse;
import com.agrimanage.interfaces.dto.UpdateSystemRuleRequest;
import com.agrimanage.interfaces.service.SystemRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SystemRuleServiceImpl implements SystemRuleService {

    private final SystemRuleRepository systemRuleRepository;
    private final AuditService auditService;

    @Override
    public List<SystemRuleResponse> listAll() {
        return systemRuleRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SystemRuleResponse create(CreateSystemRuleRequest req) {
        systemRuleRepository.findByRuleKey(req.getRuleKey()).ifPresent(r -> {
            throw new BusinessException(409, "规则键已存在: " + req.getRuleKey());
        });

        SystemRuleEntity rule = new SystemRuleEntity();
        rule.setRuleKey(req.getRuleKey());
        rule.setRuleName(req.getRuleName());
        rule.setRuleValue(req.getRuleValue());
        rule.setDescription(req.getDescription());
        rule.setEnabled(true);
        rule.setCreatedAt(LocalDateTime.now());
        systemRuleRepository.save(rule);

        auditService.logCreate(getCurrentUsername(), "SYSTEM_RULE", String.valueOf(rule.getId()),
                "创建系统规则: " + rule.getRuleKey());

        return toResponse(rule);
    }

    @Override
    @Transactional
    public SystemRuleResponse update(Long id, UpdateSystemRuleRequest req) {
        SystemRuleEntity rule = systemRuleRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("系统规则", id));

        if (req.getRuleName() != null) rule.setRuleName(req.getRuleName());
        if (req.getRuleValue() != null) rule.setRuleValue(req.getRuleValue());
        if (req.getDescription() != null) rule.setDescription(req.getDescription());
        if (req.getEnabled() != null) rule.setEnabled(req.getEnabled());
        rule.setUpdatedAt(LocalDateTime.now());
        systemRuleRepository.save(rule);

        auditService.logUpdate(getCurrentUsername(), "SYSTEM_RULE", String.valueOf(id),
                "更新系统规则: " + rule.getRuleKey());

        return toResponse(rule);
    }

    // --- private helpers ---

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private SystemRuleResponse toResponse(SystemRuleEntity rule) {
        SystemRuleResponse resp = new SystemRuleResponse();
        resp.setId(rule.getId());
        resp.setRuleKey(rule.getRuleKey());
        resp.setRuleName(rule.getRuleName());
        resp.setRuleValue(rule.getRuleValue());
        resp.setDescription(rule.getDescription());
        resp.setEnabled(rule.getEnabled());
        resp.setCreatedAt(rule.getCreatedAt());
        return resp;
    }
}
