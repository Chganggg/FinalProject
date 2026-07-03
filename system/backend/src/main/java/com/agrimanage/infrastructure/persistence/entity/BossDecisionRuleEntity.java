package com.agrimanage.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "boss_decision_rules")
public class BossDecisionRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_name", length = 200)
    private String ruleName;

    @Column(name = "rule_type", length = 50)
    private String ruleType;

    @Column(name = "threshold_value", precision = 18, scale = 2)
    private BigDecimal thresholdValue;

    @Column(name = "action_type", length = 50)
    private String actionType;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
