package com.healthycare.projectweb4.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.healthycare.projectweb4.model.entity.*;
import com.healthycare.projectweb4.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final Cloudinary cloudinary;

    // ─── Tạo Payment ─────────────────────────────────────────────────────────

    @Transactional
    public Payment createPayment(Long medicalRecordId) {
        Optional<Payment> existing = paymentRepository.findByMedicalRecordId(medicalRecordId);
        if (existing.isPresent()) return existing.get();

        MedicalRecord record = medicalRecordRepository.findById(medicalRecordId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hồ sơ khám ID=" + medicalRecordId));

        BigDecimal consultFee    = BigDecimal.valueOf(200_000);
        BigDecimal medicineTotal = calcMedicineTotal(medicalRecordId);
        BigDecimal total         = consultFee.add(medicineTotal);

        Payment payment = Payment.builder()
                .medicalRecord(record)
                .totalAmount(total)
                .status("PENDING")
                .build();
        return paymentRepository.save(payment);
    }

    // ─── Bệnh nhân upload QR ─────────────────────────────────────────────────

    @Transactional
    public Payment uploadQr(Long paymentId, MultipartFile qrFile, User patient) throws IOException {
        Payment payment = getAndValidatePatient(paymentId, patient);
        if (!"PENDING".equals(payment.getStatus())) {
            throw new IllegalStateException("Thanh toán đã được xử lý (trạng thái: " + payment.getStatus() + ")");
        }
        Map uploadResult = cloudinary.uploader().upload(
                qrFile.getBytes(),
                ObjectUtils.asMap("folder", "medisoft/payments", "resource_type", "image"));
        payment.setQrImageUrl((String) uploadResult.get("secure_url"));
        return paymentRepository.save(payment);
    }

    // ─── Admin xác nhận / từ chối ─────────────────────────────────────────────

    @Transactional
    public Payment confirm(Long paymentId, String adminNote, User admin) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy payment"));
        if (payment.getQrImageUrl() == null) {
            throw new IllegalStateException("Bệnh nhân chưa upload ảnh QR");
        }
        payment.setStatus("PAID");
        payment.setAdminNote(adminNote);
        payment.setConfirmedBy(admin);
        payment.setPaidAt(LocalDateTime.now());
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment reject(Long paymentId, String adminNote, User admin) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy payment"));
        payment.setStatus("FAILED");
        payment.setAdminNote(adminNote);
        payment.setConfirmedBy(admin);
        return paymentRepository.save(payment);
    }

    // ─── Query ───────────────────────────────────────────────────────────────

    /**
     * Load Payment kèm đầy đủ MedicalRecord → Appointment → Patient/Doctor
     * và PrescriptionItems → Medicine trong một transaction.
     * Dùng cho trang /payments/{id} để tránh LazyInitializationException.
     */
    @Transactional(readOnly = true)
    public Payment findByIdEager(Long id) {
        Payment payment = paymentRepository.findById(id).orElse(null);
        if (payment == null) return null;

        // Trigger lazy load trong transaction đang mở
        MedicalRecord record = payment.getMedicalRecord();
        if (record != null) {
            record.getAppointment().getPatient().getId();   // init patient
            record.getAppointment().getDoctor().getId();    // init doctor
            record.getDoctor().getId();                     // init doctor trên record
            // init prescriptionItems + medicine
            record.getPrescriptionItems().forEach(item -> item.getMedicine().getName());
        }
        return payment;
    }

    public Optional<Payment> findByMedicalRecord(Long recordId) {
        return paymentRepository.findByMedicalRecordId(recordId);
    }

    public Payment findById(Long id) {
        return paymentRepository.findById(id).orElse(null);
    }

    public List<Payment> findPendingWithQr() {
        return paymentRepository.findByStatus("PENDING").stream()
                .filter(p -> p.getQrImageUrl() != null)
                .toList();
    }

    public List<Payment> findAllPending() {
        return paymentRepository.findByStatus("PENDING");
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private BigDecimal calcMedicineTotal(Long recordId) {
        return prescriptionItemRepository.findByMedicalRecordId(recordId).stream()
                .map(item -> item.getMedicine().getPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Payment getAndValidatePatient(Long paymentId, User patient) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy payment"));
        Long patientId = payment.getMedicalRecord().getAppointment().getPatient().getId();
        if (!patientId.equals(patient.getId())) {
            throw new IllegalStateException("Bạn không có quyền thao tác payment này");
        }
        return payment;
    }
}