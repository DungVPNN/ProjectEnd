package com.healthycare.projectweb4.repository;

import com.healthycare.projectweb4.model.entity.Appointment;
import com.healthycare.projectweb4.model.entity.MedicalRecord;
import com.healthycare.projectweb4.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    Optional<MedicalRecord> findByAppointment(Appointment appointment);

    /**
     * CORE-07: Lấy toàn bộ hồ sơ khám của bệnh nhân (qua appointment),
     * kèm prescriptionItems và medicine để tránh N+1.
     */
    @Query("""
        SELECT DISTINCT mr FROM MedicalRecord mr
        LEFT JOIN FETCH mr.prescriptionItems pi
        LEFT JOIN FETCH pi.medicine
        WHERE mr.appointment.patient = :patient
        ORDER BY mr.id DESC
    """)
    List<MedicalRecord> findByPatientWithItems(@Param("patient") User patient);
}