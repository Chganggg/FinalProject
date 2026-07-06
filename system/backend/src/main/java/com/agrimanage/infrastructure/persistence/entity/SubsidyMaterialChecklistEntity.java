package com.agrimanage.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "subsidy_material_checklists")
public class SubsidyMaterialChecklistEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subsidy_id")
    private Long subsidyId;

    @Column(name = "material_type", length = 100)
    private String materialType;

    @Column(name = "material_name", length = 255)
    private String materialName;

    @Column(length = 30)
    private String status = "NOT_SUBMITTED";

    @Column(name = "submit_date")
    private LocalDate submitDate;

    @Column(name = "review_date")
    private LocalDate reviewDate;

    @Column(name = "review_comment", length = 500)
    private String reviewComment;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
