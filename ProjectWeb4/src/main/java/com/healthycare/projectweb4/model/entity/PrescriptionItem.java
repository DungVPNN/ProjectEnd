package com.healthycare.projectweb4.model.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "prescription_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PrescriptionItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medical_record_id", nullable = false)
    private MedicalRecord medicalRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicine_id", nullable = false)
    private Medicine medicine;

    @Column(nullable = false)
    private Integer quantity;

    private String dosage;

    /**
     * CORE-08: Trạng thái cấp phát thuốc.
     * pending_dispense → dispensed
     * pending_dispense → rejected
     */
    @Column(nullable = false)
    @Builder.Default
    private String status = "pending_dispense";

    /** Lý do từ chối (chỉ có khi status = rejected) */
    @Column(columnDefinition = "TEXT")
    private String rejectReason;
}