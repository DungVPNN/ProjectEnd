package com.healthycare.projectweb4.repository;

import com.healthycare.projectweb4.model.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository chuyên dùng cho các query thống kê tổng hợp.
 * Tái dùng AppointmentRepository làm base vì Appointment là trung tâm.
 *
 * Tất cả query đều dùng JPQL hoặc nativeQuery đã tối ưu index.
 */
@Repository
public interface StatisticsRepository extends JpaRepository<Appointment, Long> {

    // ─── Lịch hẹn ─────────────────────────────────────────────────────────────

    /** Số lịch hẹn theo từng trạng thái trong khoảng thời gian */
    @Query(value = """
        SELECT a.status, COUNT(*) as cnt
        FROM appointments a
        WHERE a.start_at BETWEEN :from AND :to
        GROUP BY a.status
    """, nativeQuery = true)
    List<Object[]> appointmentCountByStatus(@Param("from") LocalDateTime from,
                                            @Param("to")   LocalDateTime to);

    /** Số lịch hẹn theo ngày */
    @Query(value = """
        SELECT CAST(a.start_at AS DATE) as appt_date, COUNT(*) as cnt
        FROM appointments a
        WHERE a.start_at BETWEEN :from AND :to
        GROUP BY CAST(a.start_at AS DATE)
        ORDER BY appt_date
    """, nativeQuery = true)
    List<Object[]> appointmentsByDay(@Param("from") LocalDateTime from,
                                     @Param("to")   LocalDateTime to);

    // ─── Bệnh nhân ────────────────────────────────────────────────────────────

    /** Số bệnh nhân mới đăng ký theo tháng (role = 'patient') */
    @Query(value = """
        SELECT YEAR(u.created_at) as yr, MONTH(u.created_at) as mo, COUNT(*) as cnt
        FROM users u
        WHERE u.role = 'patient'
          AND u.created_at BETWEEN :from AND :to
        GROUP BY YEAR(u.created_at), MONTH(u.created_at)
        ORDER BY yr, mo
    """, nativeQuery = true)
    List<Object[]> newPatientsByMonth(@Param("from") LocalDateTime from,
                                      @Param("to")   LocalDateTime to);

    /** Tổng số bệnh nhân hiện tại */
    @Query(value = "SELECT COUNT(*) FROM users WHERE role = 'patient'", nativeQuery = true)
    long totalPatients();

    /** Tổng số bác sĩ hiện tại */
    @Query(value = "SELECT COUNT(*) FROM users WHERE role = 'doctor'", nativeQuery = true)
    long totalDoctors();

    // ─── Thuốc bán ra ─────────────────────────────────────────────────────────

    /**
     * Top thuốc bán nhiều nhất (đã dispensed) trong khoảng thời gian.
     * Trả: [medicine_name, total_qty, total_revenue]
     */
    @Query(value = """
        SELECT m.name                          as medicine_name,
               SUM(pi.quantity)                as total_qty,
               SUM(pi.quantity * m.price)      as total_revenue
        FROM prescription_items pi
        JOIN medicines m ON m.id = pi.medicine_id
        JOIN medical_records mr ON mr.id = pi.medical_record_id
        JOIN appointments a ON a.id = mr.appointment_id
        WHERE pi.status = 'dispensed'
          AND a.start_at BETWEEN :from AND :to
        GROUP BY m.id, m.name
        ORDER BY total_qty DESC
        LIMIT :topN
    """, nativeQuery = true)
    List<Object[]> topMedicinesSold(@Param("from") LocalDateTime from,
                                    @Param("to")   LocalDateTime to,
                                    @Param("topN") int topN);

    /**
     * Doanh thu thuốc theo ngày (đã dispensed).
     */
    @Query(value = """
        SELECT CAST(a.start_at AS DATE) as sale_date,
               SUM(pi.quantity * m.price) as medicine_revenue
        FROM prescription_items pi
        JOIN medicines m ON m.id = pi.medicine_id
        JOIN medical_records mr ON mr.id = pi.medical_record_id
        JOIN appointments a ON a.id = mr.appointment_id
        WHERE pi.status = 'dispensed'
          AND a.start_at BETWEEN :from AND :to
        GROUP BY CAST(a.start_at AS DATE)
        ORDER BY sale_date
    """, nativeQuery = true)
    List<Object[]> medicineRevenueByDay(@Param("from") LocalDateTime from,
                                        @Param("to")   LocalDateTime to);

    // ─── Bác sĩ ───────────────────────────────────────────────────────────────

    /** Top bác sĩ có nhiều ca khám nhất */
    @Query(value = """
        SELECT u.name, COUNT(a.id) as total_appt
        FROM appointments a
        JOIN users u ON u.id = a.doctor_id
        WHERE a.status = 'completed'
          AND a.start_at BETWEEN :from AND :to
        GROUP BY u.id, u.name
        ORDER BY total_appt DESC
        LIMIT :topN
    """, nativeQuery = true)
    List<Object[]> topDoctorsByAppointments(@Param("from") LocalDateTime from,
                                            @Param("to")   LocalDateTime to,
                                            @Param("topN") int topN);
}