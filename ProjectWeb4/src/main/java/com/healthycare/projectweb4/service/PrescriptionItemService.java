package com.healthycare.projectweb4.service;

import com.healthycare.projectweb4.model.entity.Medicine;
import com.healthycare.projectweb4.model.entity.PrescriptionItem;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.repository.MedicineRepository;
import com.healthycare.projectweb4.repository.PrescriptionItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PrescriptionItemService {

    private final PrescriptionItemRepository prescriptionItemRepository;
    private final MedicineRepository medicineRepository;

    /** CORE-08: Lấy tất cả đơn đang chờ cấp phát */
    public List<PrescriptionItem> findPendingDispense() {
        return prescriptionItemRepository.findByStatus("pending_dispense");
    }

    public List<PrescriptionItem> findByMedicalRecord(Long recordId) {
        return prescriptionItemRepository.findByMedicalRecordId(recordId);
    }

    /**
     * CORE-08: Cấp phát toàn bộ thuốc trong 1 đơn (MedicalRecord).
     * Kiểm tra tồn kho đầy đủ trước, sau đó trừ kho + cập nhật status trong 1 transaction.
     */
    @Transactional
    public void dispenseByRecord(Long medicalRecordId, User actor) {
        validateActorRole(actor);

        List<PrescriptionItem> items = prescriptionItemRepository
                .findByMedicalRecordId(medicalRecordId);

        if (items.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy đơn thuốc cho hồ sơ này");
        }

        for (PrescriptionItem item : items) {
            if (!"pending_dispense".equals(item.getStatus())) {
                throw new IllegalStateException(
                        "Thuốc '" + item.getMedicine().getName() +
                                "' không ở trạng thái chờ cấp phát (hiện tại: " + item.getStatus() + ")");
            }
        }

        // Kiểm tra tồn kho toàn bộ trước khi trừ
        for (PrescriptionItem item : items) {
            Medicine med = item.getMedicine();
            if (med.getStockQuantity() < item.getQuantity()) {
                throw new IllegalStateException(
                        "Thuốc '" + med.getName() + "' không đủ tồn kho. " +
                                "Còn lại: " + med.getStockQuantity() + ", Cần: " + item.getQuantity());
            }
        }

        for (PrescriptionItem item : items) {
            Medicine med = item.getMedicine();
            med.setStockQuantity(med.getStockQuantity() - item.getQuantity());
            medicineRepository.save(med);
            item.setStatus("dispensed");
            prescriptionItemRepository.save(item);
        }
    }

    /**
     * CORE-08: Từ chối cấp phát toàn bộ thuốc trong 1 đơn (MedicalRecord).
     * Tất cả items chuyển sang status "rejected" kèm lý do.
     */
    @Transactional
    public void rejectByRecord(Long medicalRecordId, String rejectReason, User actor) {
        validateActorRole(actor);

        if (rejectReason == null || rejectReason.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập lý do từ chối");
        }

        List<PrescriptionItem> items = prescriptionItemRepository
                .findByMedicalRecordId(medicalRecordId);

        if (items.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy đơn thuốc cho hồ sơ này");
        }

        for (PrescriptionItem item : items) {
            if (!"pending_dispense".equals(item.getStatus())) {
                throw new IllegalStateException(
                        "Đơn thuốc đã được xử lý (trạng thái: " + item.getStatus() + ")");
            }
            item.setStatus("rejected");
            item.setRejectReason(rejectReason.trim());
            prescriptionItemRepository.save(item);
        }
    }

    private void validateActorRole(User actor) {
        String role = actor.getRole().toUpperCase();
        if (!"ADMIN".equals(role) && !"DOCTOR".equals(role)) {
            throw new IllegalStateException("Bạn không có quyền thực hiện thao tác này");
        }
    }
}