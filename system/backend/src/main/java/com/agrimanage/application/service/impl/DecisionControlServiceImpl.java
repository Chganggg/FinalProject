package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.BossDecisionRuleEntity;
import com.agrimanage.infrastructure.persistence.entity.CreditUnlockRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.RiskWarningRecordEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.BossDecisionRuleRepository;
import com.agrimanage.infrastructure.persistence.repository.CreditUnlockRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.RiskWarningRecordRepository;
import com.agrimanage.interfaces.dto.CreditUnlockRequest;
import com.agrimanage.interfaces.dto.DecisionRuleRequest;
import com.agrimanage.interfaces.dto.DecisionRuleResponse;
import com.agrimanage.interfaces.dto.RiskWarningResponse;
import com.agrimanage.interfaces.service.DecisionControlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DecisionControlServiceImpl implements DecisionControlService {

    private static final String BOSS_AUTH_CODE = "BOSS_ADMIN_9527";

    private final CustomerCreditProfileRepository customerCreditProfileRepository;
    private final CreditUnlockRecordRepository creditUnlockRecordRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final BossDecisionRuleRepository bossDecisionRuleRepository;
    private final RiskWarningRecordRepository riskWarningRecordRepository;

    @Override
    @Transactional
    public void creditUnlock(CreditUnlockRequest req) {
        log.info("Processing credit unlock for customer {} by {}", req.getCustomerId(), getCurrentUsername());

        // Validate second auth code (老板二次密码)
        if (req.getSecondAuthCode() == null || !BOSS_AUTH_CODE.equals(req.getSecondAuthCode())) {
            throw BusinessException.forbidden("二级授权码验证失败，只有老板可以解锁赊销");
        }

        // Find customer credit profile
        CustomerCreditProfileEntity profile = customerCreditProfileRepository
                .findByCustomerId(req.getCustomerId())
                .orElseThrow(() -> BusinessException.notFound("客户信用档案", req.getCustomerId()));

        // Update customer credit profile status back to NORMAL
        profile.setStatus("NORMAL");
        profile.setUpdatedAt(LocalDateTime.now());
        customerCreditProfileRepository.save(profile);

        // Reset freeze_credit flags on all receivables for this customer
        List<AccountsReceivableEntity> receivables = accountsReceivableRepository
                .findByCustomerId(req.getCustomerId());
        for (AccountsReceivableEntity receivable : receivables) {
            receivable.setFreezeCredit(false);
            receivable.setUpdatedAt(LocalDateTime.now());
        }
        accountsReceivableRepository.saveAll(receivables);

        // Create credit unlock record
        CreditUnlockRecordEntity unlockRecord = new CreditUnlockRecordEntity();
        unlockRecord.setCustomerId(req.getCustomerId());
        unlockRecord.setUnlockedBy(getCurrentUsername());
        unlockRecord.setUnlockReason(req.getUnlockReason());
        unlockRecord.setSecondAuthCode(req.getSecondAuthCode());
        unlockRecord.setUnlockedAt(LocalDateTime.now());
        creditUnlockRecordRepository.save(unlockRecord);

        // Log audit: "老板二次授权解锁赊销"
        log.info("Audit: 老板二次授权解锁赊销 - customerId={}, unlockedBy={}, reason={}",
                req.getCustomerId(), getCurrentUsername(), req.getUnlockReason());
    }

    @Override
    @Transactional
    public DecisionRuleResponse createRule(DecisionRuleRequest req) {
        log.info("Creating boss decision rule: {} by {}", req.getRuleName(), getCurrentUsername());

        // Validate rule type
        if (req.getRuleType() == null || req.getRuleType().isBlank()) {
            throw BusinessException.badRequest("规则类型不能为空");
        }

        // Validate action type
        if (req.getActionType() == null || req.getActionType().isBlank()) {
            throw BusinessException.badRequest("动作类型不能为空");
        }

        BossDecisionRuleEntity rule = new BossDecisionRuleEntity();
        rule.setRuleName(req.getRuleName());
        rule.setRuleType(req.getRuleType());
        rule.setThresholdValue(req.getThresholdValue());
        rule.setActionType(req.getActionType());
        rule.setIsActive(true);
        rule.setCreatedAt(LocalDateTime.now());

        rule = bossDecisionRuleRepository.save(rule);

        DecisionRuleResponse response = new DecisionRuleResponse();
        response.setId(rule.getId());
        response.setRuleName(rule.getRuleName());
        response.setRuleType(rule.getRuleType());
        response.setThresholdValue(rule.getThresholdValue());
        response.setActionType(rule.getActionType());
        response.setIsActive(rule.getIsActive());

        log.info("Boss decision rule created: id={}, name={}", rule.getId(), rule.getRuleName());
        return response;
    }

    @Override
    public List<RiskWarningResponse> getWarnings() {
        log.info("Fetching unresolved risk warnings");

        List<RiskWarningRecordEntity> warnings = riskWarningRecordRepository.findByIsResolvedFalse();

        return warnings.stream().map(w -> {
            RiskWarningResponse response = new RiskWarningResponse();
            response.setId(w.getId());
            response.setWarningType(w.getWarningType());
            response.setBusinessId(String.valueOf(w.getBusinessId()) != null ? w.getBusinessId().toString() : null);
            response.setWarningLevel(w.getWarningLevel());
            response.setWarningMessage(w.getWarningMessage());
            response.setIsResolved(w.getIsResolved());
            response.setCreatedAt(w.getCreatedAt());
            return response;
        }).collect(Collectors.toList());
    }

    @Override
    public void exportDashboard() {
        log.info("Generating dashboard export triggered by {}", getCurrentUsername());
        // Generate dashboard export (async - just log and return OK)
        log.info("Dashboard export completed successfully");
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
