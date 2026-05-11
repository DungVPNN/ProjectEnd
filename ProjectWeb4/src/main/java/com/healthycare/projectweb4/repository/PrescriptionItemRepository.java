package com.healthycare.projectweb4.repository;

import com.healthycare.projectweb4.model.entity.PrescriptionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, Long> {

    /**
     * Lấy tất cả đơn theo status, fetch đầy đủ quan hệ để tránh LazyInitializationException.
     */
    @Query("""
        SELECT pi FROM PrescriptionItem pi
        JOIN FETCH pi.medicine
        JOIN FETCH pi.medicalRecord mr
        JOIN FETCH mr.appointment appt
        JOIN FETCH appt.patient
        JOIN FETCH appt.doctor
        WHERE pi.status = :status
        ORDER BY mr.id ASC
    """)
    List<PrescriptionItem> findByStatus(@Param("status") String status);

    List<PrescriptionItem> findByMedicalRecordId(Long medicalRecordId);
}