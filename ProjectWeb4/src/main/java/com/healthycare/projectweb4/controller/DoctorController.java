package com.healthycare.projectweb4.controller;

import com.healthycare.projectweb4.model.dto.MedicalRecordDTO;
import com.healthycare.projectweb4.model.entity.Appointment;
import com.healthycare.projectweb4.model.entity.MedicalRecord;
import com.healthycare.projectweb4.model.entity.PrescriptionItem;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.service.AppointmentService;
import com.healthycare.projectweb4.service.MedicalRecordService;
import com.healthycare.projectweb4.service.MedicineService;
import com.healthycare.projectweb4.service.PaymentService;
import com.healthycare.projectweb4.service.PrescriptionItemService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final AppointmentService appointmentService;
    private final MedicalRecordService medicalRecordService;
    private final MedicineService medicineService;
    private final PrescriptionItemService prescriptionItemService;
    private final PaymentService paymentService; // ← THÊM MỚI

    @GetMapping
    public String dashboard(HttpSession session, Model model) {
        User user = requireDoctor(session);
        if (user == null) return "redirect:/login";
        model.addAttribute("user", user);
        model.addAttribute("appointments", appointmentService.findByDoctor(user));
        model.addAttribute("pendingDispense", prescriptionItemService.findPendingDispense());
        return "doctor-dashboard";
    }

    @PostMapping("/appointments/{id}/start")
    public String startExamination(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        User doctor = requireDoctor(session);
        if (doctor == null) return "redirect:/login";
        try {
            appointmentService.startExamination(id, doctor);
            ra.addFlashAttribute("success", "Đã bắt đầu tiếp nhận ca khám");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/doctors/appointments/" + id + "/examine";
    }

    @GetMapping("/appointments/{id}/examine")
    public String examineForm(@PathVariable Long id, HttpSession session, Model model) {
        User doctor = requireDoctor(session);
        if (doctor == null) return "redirect:/login";
        Appointment appt = appointmentService.findById(id);
        if (appt == null || !appt.getDoctor().getId().equals(doctor.getId())) return "redirect:/doctors";
        model.addAttribute("appointment", appt);
        model.addAttribute("medicines", medicineService.findAll());
        model.addAttribute("medicalRecordDTO", MedicalRecordDTO.builder()
                .appointmentId(id).doctorId(doctor.getId()).build());
        medicalRecordService.findByAppointment(appt)
                .ifPresent(r -> model.addAttribute("existingRecord", r));
        return "doctor-examine";
    }

    @PostMapping("/appointments/{id}/examine")
    public String saveExamination(@PathVariable Long id, @ModelAttribute MedicalRecordDTO dto,
                                  HttpSession session, RedirectAttributes ra) {
        User doctor = requireDoctor(session);
        if (doctor == null) return "redirect:/login";
        dto.setAppointmentId(id);
        dto.setDoctorId(doctor.getId());
        try {
            MedicalRecord record = medicalRecordService.createRecord(dto, doctor);

            // ── THÊM MỚI: Tạo Payment ngay sau khi lưu hồ sơ khám ──
            paymentService.createPayment(record.getId());

            ra.addFlashAttribute("success", "Lưu kết quả khám thành công! Hóa đơn thanh toán đã được tạo.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/doctors/appointments/" + id + "/examine";
        }
        return "redirect:/doctors";
    }

    // ─── CORE-08: Cấp phát thuốc ─────────────────────────────────────────────

    @GetMapping("/dispense")
    public String dispenseList(HttpSession session, Model model) {
        User actor = requireDoctorOrAdmin(session);
        if (actor == null) return "redirect:/login";
        List<PrescriptionItem> pendingItems = prescriptionItemService.findPendingDispense();
        model.addAttribute("groupedOrders", groupByRecord(pendingItems));
        model.addAttribute("totalItems", pendingItems.size());
        model.addAttribute("user", actor);
        return "dispense-list";
    }

    @PostMapping("/dispense/record/{recordId}/confirm")
    public String confirmDispense(@PathVariable Long recordId, HttpSession session, RedirectAttributes ra) {
        User actor = requireDoctorOrAdmin(session);
        if (actor == null) return "redirect:/login";
        try {
            prescriptionItemService.dispenseByRecord(recordId, actor);
            ra.addFlashAttribute("success", "Đã cấp phát toàn bộ thuốc trong đơn thành công");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/doctors/dispense";
    }

    @PostMapping("/dispense/record/{recordId}/reject")
    public String rejectDispense(@PathVariable Long recordId,
                                 @RequestParam String rejectReason,
                                 HttpSession session, RedirectAttributes ra) {
        User actor = requireDoctorOrAdmin(session);
        if (actor == null) return "redirect:/login";
        try {
            prescriptionItemService.rejectByRecord(recordId, rejectReason, actor);
            ra.addFlashAttribute("success", "Đã từ chối đơn thuốc");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/doctors/dispense";
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Map<MedicalRecord, List<PrescriptionItem>> groupByRecord(List<PrescriptionItem> items) {
        Map<MedicalRecord, List<PrescriptionItem>> map = new LinkedHashMap<>();
        for (PrescriptionItem item : items) {
            map.computeIfAbsent(item.getMedicalRecord(), k -> new ArrayList<>()).add(item);
        }
        return map;
    }

    private User requireDoctor(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || !"DOCTOR".equalsIgnoreCase(user.getRole())) return null;
        return user;
    }

    private User requireDoctorOrAdmin(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return null;
        String role = user.getRole().toUpperCase();
        if (!"DOCTOR".equals(role) && !"ADMIN".equals(role)) return null;
        return user;
    }
}