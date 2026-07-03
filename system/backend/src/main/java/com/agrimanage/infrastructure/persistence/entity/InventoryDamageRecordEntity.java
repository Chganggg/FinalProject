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
@Table(name = "inventory_damage_records")
public class InventoryDamageRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "record_no", length = 50)
    private String recordNo;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "quantity", precision = 18, scale = 2)
    private BigDecimal quantity;

    @Column(name = "damage_reason", length = 500)
    private String damageReason;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "responsible_person", length = 50)
    private String responsiblePerson;

    @Column(name = "disposal_type", length = 50)
    private String disposalType;

    @Column(name = "disposal_status", length = 20)
    private String disposalStatus;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
