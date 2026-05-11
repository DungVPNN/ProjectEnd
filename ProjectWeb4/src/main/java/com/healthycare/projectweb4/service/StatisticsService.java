package com.healthycare.projectweb4.service;

import com.healthycare.projectweb4.repository.PaymentRepository;
import com.healthycare.projectweb4.repository.StatisticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final StatisticsRepository statsRepo;
    private final PaymentRepository paymentRepo;

    // ─── Summary card ────────────────────────────────────────────────────────

    public Map<String, Object> getSummary(LocalDateTime from, LocalDateTime to) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRevenue",   paymentRepo.totalRevenue(from, to));
        summary.put("totalPaid",      paymentRepo.countPaid(from, to));
        summary.put("totalPatients",  statsRepo.totalPatients());
        summary.put("totalDoctors",   statsRepo.totalDoctors());

        List<Object[]> apptStatus = statsRepo.appointmentCountByStatus(from, to);
        long scheduled = 0, inProgress = 0, completed = 0, cancelled = 0;
        for (Object[] row : apptStatus) {
            String status = (String) row[0];
            long cnt = ((Number) row[1]).longValue();
            switch (status) {
                case "scheduled"   -> scheduled = cnt;
                case "in_progress" -> inProgress = cnt;
                case "completed"   -> completed = cnt;
                case "cancelled"   -> cancelled = cnt;
            }
        }
        summary.put("apptScheduled",   scheduled);
        summary.put("apptInProgress",  inProgress);
        summary.put("apptCompleted",   completed);
        summary.put("apptCancelled",   cancelled);
        summary.put("apptTotal", scheduled + inProgress + completed + cancelled);

        return summary;
    }

    // ─── Revenue chart ────────────────────────────────────────────────────────

    public Map<String, Object> getRevenueChart(LocalDateTime from, LocalDateTime to, String mode) {
        List<Object[]> rows = "month".equals(mode)
                ? paymentRepo.revenueByMonth(from, to)
                : paymentRepo.revenueByDay(from, to);

        List<String> labels = new ArrayList<>();
        List<BigDecimal> data = new ArrayList<>();

        DateTimeFormatter dayFmt   = DateTimeFormatter.ofPattern("dd/MM");
        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MM/yyyy");

        for (Object[] row : rows) {
            if ("month".equals(mode)) {
                int yr = ((Number) row[0]).intValue();
                int mo = ((Number) row[1]).intValue();
                labels.add(LocalDate.of(yr, mo, 1).format(monthFmt));
                data.add(toBigDecimal(row[2]));
            } else {
                labels.add(toLocalDate(row[0]).format(dayFmt));
                data.add(toBigDecimal(row[1]));
            }
        }

        Map<String, Object> chart = new LinkedHashMap<>();
        chart.put("labels", labels);
        chart.put("data",   data);
        return chart;
    }

    // ─── Appointments chart ───────────────────────────────────────────────────

    public Map<String, Object> getAppointmentsChart(LocalDateTime from, LocalDateTime to) {
        List<Object[]> rows = statsRepo.appointmentsByDay(from, to);
        List<String> labels = new ArrayList<>();
        List<Long>   data   = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");

        for (Object[] row : rows) {
            labels.add(toLocalDate(row[0]).format(fmt));
            data.add(((Number) row[1]).longValue());
        }

        Map<String, Object> chart = new LinkedHashMap<>();
        chart.put("labels", labels);
        chart.put("data",   data);
        return chart;
    }

    // ─── Medicine revenue chart ───────────────────────────────────────────────

    public Map<String, Object> getMedicineRevenueChart(LocalDateTime from, LocalDateTime to) {
        List<Object[]> rows = statsRepo.medicineRevenueByDay(from, to);
        List<String>     labels  = new ArrayList<>();
        List<BigDecimal> data    = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");

        for (Object[] row : rows) {
            labels.add(toLocalDate(row[0]).format(fmt));
            data.add(toBigDecimal(row[1]));
        }

        Map<String, Object> chart = new LinkedHashMap<>();
        chart.put("labels", labels);
        chart.put("data",   data);
        return chart;
    }

    // ─── Top medicines ────────────────────────────────────────────────────────

    public List<Map<String, Object>> getTopMedicines(LocalDateTime from, LocalDateTime to, int topN) {
        List<Object[]> rows = statsRepo.topMedicinesSold(from, to, topN);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name",    row[0]);
            item.put("qty",     ((Number) row[1]).longValue());
            item.put("revenue", toBigDecimal(row[2]));
            result.add(item);
        }
        return result;
    }

    // ─── Top doctors ─────────────────────────────────────────────────────────

    public List<Map<String, Object>> getTopDoctors(LocalDateTime from, LocalDateTime to, int topN) {
        List<Object[]> rows = statsRepo.topDoctorsByAppointments(from, to, topN);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name",  row[0]);
            item.put("total", ((Number) row[1]).longValue());
            result.add(item);
        }
        return result;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    /**
     * Native queries có thể trả về java.sql.Date (JDBC) hoặc java.time.LocalDate (Hibernate 6+).
     * Method này xử lý cả 2 trường hợp.
     */
    private LocalDate toLocalDate(Object val) {
        if (val == null) return LocalDate.now();
        if (val instanceof LocalDate ld) return ld;
        if (val instanceof java.sql.Date d) return d.toLocalDate();
        // fallback: parse string (yyyy-MM-dd)
        return LocalDate.parse(val.toString().substring(0, 10));
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        return BigDecimal.valueOf(((Number) val).doubleValue());
    }
}