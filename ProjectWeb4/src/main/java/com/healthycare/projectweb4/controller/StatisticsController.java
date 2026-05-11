package com.healthycare.projectweb4.controller;

import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.service.StatisticsService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Controller
@RequestMapping("/admin/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * GET /admin/statistics
     * Tham số:
     *   from  – ngày bắt đầu (yyyy-MM-dd), mặc định: đầu tháng hiện tại
     *   to    – ngày kết thúc (yyyy-MM-dd), mặc định: hôm nay
     *   mode  – "day" | "month", mặc định: "day"
     */
    @GetMapping
    public String statistics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "day") String mode,
            HttpSession session, Model model) {

        User admin = requireAdmin(session);
        if (admin == null) return "redirect:/login";

        // Mặc định: từ đầu tháng → hôm nay
        if (from == null) from = LocalDate.now().withDayOfMonth(1);
        if (to   == null) to   = LocalDate.now();

        LocalDateTime dtFrom = from.atStartOfDay();
        LocalDateTime dtTo   = to.atTime(LocalTime.MAX);

        model.addAttribute("user",       admin);
        model.addAttribute("from",       from);
        model.addAttribute("to",         to);
        model.addAttribute("mode",       mode);

        // Summary cards
        model.addAttribute("summary",    statisticsService.getSummary(dtFrom, dtTo));

        // Charts (JSON-safe lists)
        model.addAttribute("revenueChart",         statisticsService.getRevenueChart(dtFrom, dtTo, mode));
        model.addAttribute("appointmentsChart",    statisticsService.getAppointmentsChart(dtFrom, dtTo));
        model.addAttribute("medicineRevenueChart", statisticsService.getMedicineRevenueChart(dtFrom, dtTo));

        // Tables
        model.addAttribute("topMedicines", statisticsService.getTopMedicines(dtFrom, dtTo, 10));
        model.addAttribute("topDoctors",   statisticsService.getTopDoctors(dtFrom, dtTo, 5));

        return "admin-statistics";
    }

    private User requireAdmin(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) return null;
        return user;
    }
}