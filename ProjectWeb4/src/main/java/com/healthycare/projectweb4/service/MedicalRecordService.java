package com.healthycare.projectweb4.service;

import com.healthycare.projectweb4.model.dto.MedicalRecordDTO;
import com.healthycare.projectweb4.model.dto.PrescriptionItemDTO;
import com.healthycare.projectweb4.model.entity.*;
import com.healthycare.projectweb4.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicineRepository medicineRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;

    // ─── CORE-06: Tạo hồ sơ khám bệnh ───────────────────────────────────────

    /**
     * Bác sĩ lưu kết quả khám + kê đơn thuốc.
     * Dùng @Transactional: nếu bất kỳ bước nào lỗi, toàn bộ rollback.
     *
     * Flow:
     * 1. Kiểm tra appointment tồn tại & đang "in_progress"
     * 2. Tạo MedicalRecord
     * 3. Với mỗi thuốc trong đơn: kiểm tra tồn kho, tạo PrescriptionItem
     * 4. Chuyển appointment → "completed"
     */
    @Transactional
    public MedicalRecord createRecord(MedicalRecordDTO dto, User doctor) {
        Appointment appointment = appointmentRepository.findById(dto.getAppointmentId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lịch hẹn"));

        if (!"in_progress".equals(appointment.getStatus())) {
            throw new IllegalStateException("Lịch hẹn phải ở trạng thái 'Đang khám' mới được lưu kết quả");
        }
        if (!appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new IllegalStateException("Bạn không có quyền ghi hồ sơ này");
        }
        if (medicalRecordRepository.findByAppointment(appointment).isPresent()) {
            throw new IllegalStateException("Lịch hẹn này đã có hồ sơ khám");
        }

        // Bước 1: Tạo MedicalRecord (chưa có prescription items)
        MedicalRecord record = MedicalRecord.builder()
                .appointment(appointment)
                .doctor(doctor)
                .diagnosis(dto.getDiagnosis())
                .build();
        record = medicalRecordRepository.save(record);

        // Bước 2: Tạo PrescriptionItems — kiểm tra tồn kho từng loại
        if (dto.getPrescriptionItems() != null) {
            for (PrescriptionItemDTO itemDto : dto.getPrescriptionItems()) {
                Medicine medicine = medicineRepository.findById(itemDto.getMedicineId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Không tìm thấy thuốc ID=" + itemDto.getMedicineId()));

                if (medicine.getStockQuantity() < itemDto.getQuantity()) {
                    throw new IllegalStateException(
                            "Thuốc '" + medicine.getName() + "' không đủ tồn kho. " +
                                    "Còn lại: " + medicine.getStockQuantity());
                }

                PrescriptionItem item = PrescriptionItem.builder()
                        .medicalRecord(record)
                        .medicine(medicine)
                        .quantity(itemDto.getQuantity())
                        .dosage(itemDto.getDosage())
                        .build();
                prescriptionItemRepository.save(item);
            }
        }

        // Bước 3: Chuyển trạng thái appointment → completed
        appointment.setStatus("completed");
        appointmentRepository.save(appointment);

        return record;
    }

    // ─── CORE-07: Tra cứu hồ sơ ──────────────────────────────────────────────

    /** Bệnh nhân xem lịch sử khám của mình */
    public List<MedicalRecord> getHistoryByPatient(User patient) {
        return medicalRecordRepository.findByPatientWithItems(patient);
    }

    /** Lấy chi tiết 1 hồ sơ (bác sĩ hoặc bệnh nhân liên quan) */
    public MedicalRecord findById(Long id) {
        return medicalRecordRepository.findById(id).orElse(null);
    }

    public Optional<MedicalRecord> findByAppointment(Appointment appointment) {
        return medicalRecordRepository.findByAppointment(appointment);
    }
}