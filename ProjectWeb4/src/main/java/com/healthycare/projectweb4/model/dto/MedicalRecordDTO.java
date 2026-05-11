package com.healthycare.projectweb4.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalRecordDTO {
    private Long id;

    @NotNull(message = "appointmentId không được để trống")
    private Long appointmentId;

    @NotNull(message = "doctorId không được để trống")
    private Long doctorId;

    private String diagnosis;
    private String notes;

    // danh sách thuốc kê kèm (medicineId, quantity, dosage)
    private List<PrescriptionItemDTO> prescriptionItems;
}
