package com.healthycare.projectweb4.model.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentDTO {
    private Long id;
    private Long medicalRecordId;
    private BigDecimal totalAmount;
    private String status;
    private String qrImageUrl;
    private String adminNote;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;

    // Thông tin hiển thị kèm theo
    private String patientName;
    private String doctorName;
    private String diagnosis;
    private LocalDateTime appointmentTime;
}