package com.healthycare.projectweb4.controller;

import com.healthycare.projectweb4.model.entity.Payment;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.service.PaymentService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * GET /payments/{paymentId}
     * Hiển thị thông tin hồ sơ + giá + form upload QR.
     */
    @GetMapping("/payments/{paymentId}")
    public String paymentPage(@PathVariable Long paymentId,
                              HttpSession session, Model model) {
        User patient = requirePatient(session);
        if (patient == null) return "redirect:/login";

        // Dùng findByIdEager để load đầy đủ prescriptionItems + medicine trong 1 transaction
        Payment payment = paymentService.findByIdEager(paymentId);
        if (payment == null) return "redirect:/patients";

        Long ownerId = payment.getMedicalRecord().getAppointment().getPatient().getId();
        if (!ownerId.equals(patient.getId())) return "redirect:/patients";

        model.addAttribute("payment", payment);
        model.addAttribute("user", patient);
        return "payment";
    }

    /**
     * POST /payments/{paymentId}/upload-qr
     * Bệnh nhân upload ảnh chuyển khoản / QR.
     */
    @PostMapping("/payments/{paymentId}/upload-qr")
    public String uploadQr(@PathVariable Long paymentId,
                           @RequestParam("qrFile") MultipartFile qrFile,
                           HttpSession session,
                           RedirectAttributes ra) {
        User patient = requirePatient(session);
        if (patient == null) return "redirect:/login";

        try {
            paymentService.uploadQr(paymentId, qrFile, patient);
            ra.addFlashAttribute("success", "Đã gửi ảnh thanh toán. Vui lòng chờ admin xác nhận.");
        } catch (IOException e) {
            ra.addFlashAttribute("error", "Không thể upload ảnh: " + e.getMessage());
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/payments/" + paymentId;
    }

    // ─── Admin ────────────────────────────────────────────────────────────────

    @GetMapping("/admin/payments")
    public String adminPaymentList(HttpSession session, Model model) {
        User admin = requireAdmin(session);
        if (admin == null) return "redirect:/login";
        model.addAttribute("pendingPayments", paymentService.findPendingWithQr());
        model.addAttribute("allPending",      paymentService.findAllPending());
        model.addAttribute("user", admin);
        return "admin-payments";
    }

    @PostMapping("/admin/payments/{paymentId}/confirm")
    public String adminConfirm(@PathVariable Long paymentId,
                               @RequestParam(required = false) String adminNote,
                               HttpSession session, RedirectAttributes ra) {
        User admin = requireAdmin(session);
        if (admin == null) return "redirect:/login";
        try {
            paymentService.confirm(paymentId, adminNote, admin);
            ra.addFlashAttribute("success", "Đã xác nhận thanh toán thành công!");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/payments";
    }

    @PostMapping("/admin/payments/{paymentId}/reject")
    public String adminReject(@PathVariable Long paymentId,
                              @RequestParam String adminNote,
                              HttpSession session, RedirectAttributes ra) {
        User admin = requireAdmin(session);
        if (admin == null) return "redirect:/login";
        try {
            paymentService.reject(paymentId, adminNote, admin);
            ra.addFlashAttribute("success", "Đã từ chối thanh toán.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/payments";
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private User requirePatient(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || !"PATIENT".equalsIgnoreCase(user.getRole())) return null;
        return user;
    }

    private User requireAdmin(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) return null;
        return user;
    }
}