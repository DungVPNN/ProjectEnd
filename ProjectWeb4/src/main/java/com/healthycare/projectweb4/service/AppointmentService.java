package com.healthycare.projectweb4.service;

import com.healthycare.projectweb4.model.dto.AppointmentDTO;
import com.healthycare.projectweb4.model.entity.Appointment;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.repository.AppointmentRepository;
import com.healthycare.projectweb4.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    // ─── Read ────────────────────────────────────────────────────────────────

    public List<Appointment> findByDoctor(User doctor) {
        return appointmentRepository.findByDoctor(doctor);
    }

    public List<Appointment> findByPatient(User patient) {
        return appointmentRepository.findByPatient(patient);
    }

    public List<Appointment> findByPatientOrderByDate(User patient) {
        return appointmentRepository.findByPatientOrderByStartAtDesc(patient);
    }

    public List<Appointment> findAll() {
        return appointmentRepository.findAll();
    }

    public Appointment findById(Long id) {
        return appointmentRepository.findById(id).orElse(null);
    }

    public List<Appointment> findScheduledByDoctor(User doctor) {
        return appointmentRepository.findByDoctorAndStatus(doctor, "scheduled");
    }

    // ─── CORE-05: Booking ────────────────────────────────────────────────────

    /**
     * Đặt lịch khám.
     * Giới hạn: bệnh nhân chỉ được có 1 lịch hẹn đang active
     * (scheduled hoặc in_progress) tại một thời điểm.
     */
    @Transactional
    public Appointment book(AppointmentDTO dto) {
        User doctor = userRepository.findById(dto.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy bác sĩ"));
        User patient = userRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy bệnh nhân"));

        // ── Kiểm tra bệnh nhân có lịch active chưa ──
        boolean hasActive = appointmentRepository.findByPatient(patient).stream()
                .anyMatch(a -> "scheduled".equals(a.getStatus())
                        || "in_progress".equals(a.getStatus()));
        if (hasActive) {
            throw new IllegalStateException(
                    "Bạn đang có một lịch hẹn chưa hoàn thành. " +
                            "Vui lòng chờ lịch đó hoàn tất hoặc hủy trước khi đặt lịch mới.");
        }

        validateTimeRange(dto.getStartAt(), dto.getEndAt());
        checkConflicts(doctor, patient, dto.getStartAt(), dto.getEndAt(), null);

        Appointment appt = Appointment.builder()
                .doctor(doctor)
                .patient(patient)
                .startAt(dto.getStartAt())
                .endAt(dto.getEndAt())
                .reason(dto.getReason())
                .status("scheduled")
                .build();
        return appointmentRepository.save(appt);
    }

    /**
     * CORE-05: Lấy các slot giờ còn trống của bác sĩ trong ngày.
     */
    public List<LocalDateTime> getAvailableSlots(Long doctorId, LocalDate date) {
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy bác sĩ"));

        LocalDateTime dayStart = date.atTime(LocalTime.of(8, 0));
        List<Appointment> busyAppts = appointmentRepository.findByDoctorAndDate(doctor, dayStart);

        List<LocalDateTime> slots = new ArrayList<>();
        LocalDateTime cursor = dayStart;
        LocalDateTime dayEnd = date.atTime(LocalTime.of(17, 0));

        while (cursor.isBefore(dayEnd)) {
            LocalDateTime slotEnd = cursor.plusMinutes(30);
            boolean busy = false;
            for (Appointment a : busyAppts) {
                if (cursor.isBefore(a.getEndAt()) && slotEnd.isAfter(a.getStartAt())) {
                    busy = true;
                    break;
                }
            }
            if (!busy) slots.add(cursor);
            cursor = slotEnd;
        }
        return slots;
    }

    // ─── CORE-06: Status transitions ─────────────────────────────────────────

    @Transactional
    public Appointment startExamination(Long appointmentId, User doctor) {
        Appointment appt = getAndValidateDoctor(appointmentId, doctor);
        if (!"scheduled".equals(appt.getStatus())) {
            throw new IllegalStateException("Lịch hẹn không ở trạng thái Chờ khám");
        }
        appt.setStatus("in_progress");
        return appointmentRepository.save(appt);
    }

    @Transactional
    public Appointment cancel(Long appointmentId, User actor) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lịch hẹn"));
        appt.setStatus("cancelled");
        return appointmentRepository.save(appt);
    }

    // ─── Internal ────────────────────────────────────────────────────────────

    private void validateTimeRange(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) throw new IllegalArgumentException("Thời gian không hợp lệ");
        if (!end.isAfter(start)) throw new IllegalArgumentException("Giờ kết thúc phải sau giờ bắt đầu");
        if (start.isBefore(LocalDateTime.now())) throw new IllegalArgumentException("Không thể đặt lịch trong quá khứ");
    }

    private void checkConflicts(User doctor, User patient,
                                LocalDateTime start, LocalDateTime end,
                                Long excludeId) {
        if (appointmentRepository.existsDoctorConflict(doctor, start, end, excludeId)) {
            throw new IllegalStateException("Bác sĩ đã có lịch hẹn trong khung giờ này");
        }
        if (appointmentRepository.existsPatientConflict(patient, start, end, excludeId)) {
            throw new IllegalStateException("Bạn đã có lịch hẹn khác trong khung giờ này");
        }
    }

    private Appointment getAndValidateDoctor(Long appointmentId, User doctor) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lịch hẹn"));
        if (!appt.getDoctor().getId().equals(doctor.getId())) {
            throw new IllegalStateException("Bạn không có quyền thao tác lịch hẹn này");
        }
        return appt;
    }

    public Appointment save(Appointment appointment) {
        return appointmentRepository.save(appointment);
    }

    public void deleteById(Long id) {
        appointmentRepository.deleteById(id);
    }
}