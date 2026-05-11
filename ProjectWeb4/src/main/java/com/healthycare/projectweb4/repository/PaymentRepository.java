package com.healthycare.projectweb4.repository;

import com.healthycare.projectweb4.model.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByMedicalRecordId(Long medicalRecordId);

    List<Payment> findByStatus(String status);

    /**
     * THÊM MỚI: Lấy tất cả Payment của các appointment thuộc bệnh nhân,
     * để build paymentMap trong PatientController dashboard.
     * Trả về Payment kèm MedicalRecord (fetch join) để tránh N+1.
     */
    @Query("""
        SELECT p FROM Payment p
        JOIN FETCH p.medicalRecord mr
        WHERE mr.appointment.id IN :appointmentIds
    """)
    List<Payment> findByAppointmentIdIn(@Param("appointmentIds") List<Long> appointmentIds);

    // ─── STATISTICS QUERIES ───────────────────────────────────────────────────

    @Query(value = """
        SELECT CAST(p.paid_at AS DATE) as pay_date,
               SUM(p.total_amount)     as revenue
        FROM payments p
        WHERE p.status = 'PAID'
          AND p.paid_at BETWEEN :from AND :to
        GROUP BY CAST(p.paid_at AS DATE)
        ORDER BY pay_date
    """, nativeQuery = true)
    List<Object[]> revenueByDay(@Param("from") LocalDateTime from,
                                @Param("to")   LocalDateTime to);

    @Query(value = """
        SELECT YEAR(p.paid_at)  as yr,
               MONTH(p.paid_at) as mo,
               SUM(p.total_amount) as revenue
        FROM payments p
        WHERE p.status = 'PAID'
          AND p.paid_at BETWEEN :from AND :to
        GROUP BY YEAR(p.paid_at), MONTH(p.paid_at)
        ORDER BY yr, mo
    """, nativeQuery = true)
    List<Object[]> revenueByMonth(@Param("from") LocalDateTime from,
                                  @Param("to")   LocalDateTime to);

    @Query("""
        SELECT COALESCE(SUM(p.totalAmount), 0)
        FROM Payment p
        WHERE p.status = 'PAID'
          AND p.paidAt BETWEEN :from AND :to
    """)
    BigDecimal totalRevenue(@Param("from") LocalDateTime from,
                            @Param("to")   LocalDateTime to);

    @Query("""
        SELECT COUNT(p) FROM Payment p
        WHERE p.status = 'PAID'
          AND p.paidAt BETWEEN :from AND :to
    """)
    long countPaid(@Param("from") LocalDateTime from,
                   @Param("to")   LocalDateTime to);
}