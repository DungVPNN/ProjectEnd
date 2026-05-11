package com.healthycare.projectweb4.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PrescriptionItemDTO {
    private Long id;

    @NotNull(message = "medicalRecordId không được để trống")
    private Long medicalRecordId;

    @NotNull(message = "medicineId không được để trống")
    private Long medicineId;

    @Min(value = 1, message = "Số lượng phải >= 1")
    private Integer quantity;

    private String dosage;
    private String note;
}