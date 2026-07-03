package com.agrimanage.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "price_rule_conflicts")
public class PriceRuleConflictEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "simulation_id")
    private Long simulationId;

    @Column(name = "rule1_id")
    private Long rule1Id;

    @Column(name = "rule2_id")
    private Long rule2Id;

    @Column(name = "conflict_description", length = 500)
    private String conflictDescription;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
