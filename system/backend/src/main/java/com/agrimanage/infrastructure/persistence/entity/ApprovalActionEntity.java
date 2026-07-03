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
@Table(name = "approval_actions")
public class ApprovalActionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(length = 50)
    private String action;

    @Column(length = 1000)
    private String comment;

    @Column(length = 50)
    private String operator;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
