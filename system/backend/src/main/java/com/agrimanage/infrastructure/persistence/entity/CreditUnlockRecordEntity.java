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
@Table(name = "credit_unlock_records")
public class CreditUnlockRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "unlocked_by", length = 50)
    private String unlockedBy;

    @Column(name = "unlock_reason", length = 500)
    private String unlockReason;

    @Column(name = "second_auth_code", length = 100)
    private String secondAuthCode;

    @Column(name = "unlocked_at")
    private LocalDateTime unlockedAt;
}
