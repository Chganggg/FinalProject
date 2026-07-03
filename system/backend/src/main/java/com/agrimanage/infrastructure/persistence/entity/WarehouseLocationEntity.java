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
@Table(name = "warehouse_locations")
public class WarehouseLocationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Column(name = "location_code", length = 50)
    private String locationCode;

    @Column(name = "location_type", length = 50)
    private String locationType;

    @Column(name = "allowed_toxicity_level", length = 20)
    private String allowedToxicityLevel;

    @Column(name = "capacity", precision = 18, scale = 2)
    private BigDecimal capacity;

    @Column(name = "current_occupancy", precision = 18, scale = 2)
    private BigDecimal currentOccupancy;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
