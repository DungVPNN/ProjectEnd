package com.healthycare.projectweb4.controller;

import com.healthycare.projectweb4.model.dto.AppointmentDTO;
import com.healthycare.projectweb4.model.entity.Appointment;
import com.healthycare.projectweb4.model.entity.MedicalRecord;
import com.healthycare.projectweb4.model.entity.Payment;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.repository.PaymentRepository;
import com.healthycare.projectweb4.repository.SpecialtyRepository;
import com.healthycare.projectweb4.repository.UserRepository;
import com.healthycare.projectweb4.service.AppointmentService;
import com.healthycare.projectweb4.service.MedicalRecordService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/patients")
@RequiredArgsConstructor
public class PatientController {

    private final AppointmentService appointmentService;
    private final MedicalRecordService medicalRecordService;
    private final UserRepository userRepository;
    private final SpecialtyRepository specialtyRepository;
    private final PaymentRepository paymentRepository; // THÊM MỚI

    // ─── Dashboard ───────────────────────────────────────────────────────────

    @GetMapping
    public String dashboard(HttpSession session, Model model) {
        User user = requirePatient(session);
        if (user == null) return "redirect:/login";

        List<Appointment> appointments = appointmentService.findByPatientOrderByDate(user);

        // ── THÊM MỚI: Build paymentMap (appointmentId → Payment) ──
        // Lấy id của tất cả appointments có status completed
        List<Long> apptIds = appointments.stream()
                .filter(a -> "completed".equals(a.getStatus()))
                .map(Appointment::getId)
                .collect(Collectors.toList());

        Map<Long, Payment> paymentMap = java.util.Collections.emptyMap();
        if (!apptIds.isEmpty()) {
            List<Payment> payments = paymentRepository.findByAppointmentIdIn(apptIds);
            // Key: appointmentId → Payment
            paymentMap = payments.stream()
                    .collect(Collectors.toMap(
                            p -> p.getMedicalRecord().getAppointment().getId(),
                            p -> p
                    ));
        }

        model.addAttribute("user", user);
        model.addAttribute("appointments", appointments);
        model.addAttribute("paymentMap", paymentMap); // THÊM MỚI
        return "patient-dashboard";
    }

    // ─── CORE-05: Đặt lịch khám ──────────────────────────────────────────────

    @GetMapping("/book")
    public String bookStep1(HttpSession session, Model model) {
        if (requirePatient(session) == null) return "redirect:/login";
        model.addAttribute("specialties", specialtyRepository.findAll());
        return "patient-book-step1";
    }

    @GetMapping("/book/doctors")
    public String bookStep2(@RequestParam String specialty,
                            HttpSession session, Model model) {
        if (requirePatient(session) == null) return "redirect:/login";
        List<User> doctors = userRepository.findByRoleAndSpecialty("doctor", specialty);
        model.addAttribute("doctors", doctors);
        model.addAttribute("specialty", specialty);
        return "patient-book-step2";
    }

    @GetMapping("/book/slots")
    public String bookStep3(@RequestParam Long doctorId,
                            @RequestParam(required = false)
                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            HttpSession session, Model model) {
        if (requirePatient(session) == null) return "redirect:/login";
        if (date == null) date = LocalDate.now().plusDays(1);

        User doctor = userRepository.findById(doctorId).orElse(null);
        if (doctor == null) return "redirect:/patients/book";

        List<LocalDateTime> slots = appointmentService.getAvailableSlots(doctorId, date);
        model.addAttribute("doctor", doctor);
        model.addAttribute("date", date);
        model.addAttribute("slots", slots);
        return "patient-book-step3";
    }

    @PostMapping("/book/confirm")
    public String bookConfirm(@RequestParam Long doctorId,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startAt,
                              @RequestParam(required = false) String reason,
                              HttpSession session,
                              RedirectAttributes ra) {
        User patient = requirePatient(session);
        if (patient == null) return "redirect:/login";

        AppointmentDTO dto = AppointmentDTO.builder()
                .patientId(patient.getId())
                .doctorId(doctorId)
                .startAt(startAt)
                .endAt(startAt.plusMinutes(30))
                .reason(reason)
                .build();

        try {
            appointmentService.book(dto);
            ra.addFlashAttribute("success", "Đặt lịch thành công!");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/patients";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancelAppointment(@PathVariable Long id,
                                    HttpSession session,
                                    RedirectAttributes ra) {
        User patient = requirePatient(session);
        if (patient == null) return "redirect:/login";

        Appointment appt = appointmentService.findById(id);
        if (appt == null || !appt.getPatient().getId().equals(patient.getId())) {
            ra.addFlashAttribute("error", "Không tìm thấy lịch hẹn");
            return "redirect:/patients";
        }
        appointmentService.cancel(id, patient);
        ra.addFlashAttribute("success", "Đã hủy lịch hẹn");
        return "redirect:/patients";
    }

    // ─── CORE-07: Hồ sơ y tế ─────────────────────────────────────────────────

    @GetMapping("/records")
    public String medicalHistory(HttpSession session, Model model) {
        User patient = requirePatient(session);
        if (patient == null) return "redirect:/login";
        List<MedicalRecord> records = medicalRecordService.getHistoryByPatient(patient);
        model.addAttribute("records", records);
        model.addAttribute("user", patient);
        return "patient-records";
    }

    // ─── Helper ───────────────────────────────────────────────────────────────

    private User requirePatient(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || !"PATIENT".equalsIgnoreCase(user.getRole())) return null;
        return user;
    }
}