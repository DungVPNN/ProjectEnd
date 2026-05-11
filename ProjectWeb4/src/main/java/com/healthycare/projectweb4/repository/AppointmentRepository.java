package com.healthycare.projectweb4.repository;

import com.healthycare.projectweb4.model.entity.Appointment;
import com.healthycare.projectweb4.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByDoctor(User doctor);
    List<Appointment> findByPatient(User patient);

    /**
     * CORE-05: Kiểm tra bác sĩ có bị trùng lịch không.
     * Hai khoảng [s1,e1] và [s2,e2] giao nhau khi: s1 < e2 AND e1 > s2
     */
    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.doctor = :doctor
          AND a.status NOT IN ('cancelled')
          AND a.startAt < :endAt
          AND a.endAt > :startAt
          AND (:excludeId IS NULL OR a.id <> :excludeId)
    """)
    boolean existsDoctorConflict(
            @Param("doctor") User doctor,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt,
            @Param("excludeId") Long excludeId
    );

    /**
     * CORE-05: Kiểm tra bệnh nhân có bị trùng lịch không.
     */
    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.patient = :patient
          AND a.status NOT IN ('cancelled')
          AND a.startAt < :endAt
          AND a.endAt > :startAt
          AND (:excludeId IS NULL OR a.id <> :excludeId)
    """)
    boolean existsPatientConflict(
            @Param("patient") User patient,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt,
            @Param("excludeId") Long excludeId
    );

    /**
     * CORE-05: Lấy các slot đã bận của bác sĩ trong 1 ngày (để hiển thị giờ trống).
     */
    @Query("""
        SELECT a FROM Appointment a
        WHERE a.doctor = :doctor
          AND a.status NOT IN ('cancelled')
          AND CAST(a.startAt AS date) = CAST(:date AS date)
        ORDER BY a.startAt
    """)
    List<Appointment> findByDoctorAndDate(
            @Param("doctor") User doctor,
            @Param("date") LocalDateTime date
    );

    /**
     * CORE-06: Lấy danh sách lịch hẹn của bác sĩ theo trạng thái.
     */
    List<Appointment> findByDoctorAndStatus(User doctor, String status);

    /**
     * CORE-07: Lấy toàn bộ lịch sử khám của bệnh nhân kèm thông tin liên quan,
     * sắp xếp mới nhất trước.
     */
    @Query("""
        SELECT a FROM Appointment a
        LEFT JOIN FETCH a.doctor
        WHERE a.patient = :patient
        ORDER BY a.startAt DESC
    """)
    List<Appointment> findByPatientOrderByStartAtDesc(@Param("patient") User patient);
}