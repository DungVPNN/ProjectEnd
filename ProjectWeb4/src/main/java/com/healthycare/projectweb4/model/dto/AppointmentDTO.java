package com.healthycare.projectweb4.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointmentDTO {
    private Long id;

    @NotNull(message = "patientId không được để trống")
    private Long patientId;

    @NotNull(message = "doctorId không được để trống")
    private Long doctorId;

    @NotNull(message = "startAt không được để trống")
    private LocalDateTime startAt;

    @NotNull(message = "endAt không được để trống")
    private LocalDateTime endAt;

    // PENDING, CONFIRMED, COMPLETED, CANCELLED
    private String status;

    private String reason;
}
