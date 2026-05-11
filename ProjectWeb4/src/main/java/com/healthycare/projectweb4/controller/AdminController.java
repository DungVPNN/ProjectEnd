package com.healthycare.projectweb4.controller;

import com.healthycare.projectweb4.model.dto.MedicineDTO;
import com.healthycare.projectweb4.model.entity.Medicine;
import com.healthycare.projectweb4.model.entity.MedicalRecord;
import com.healthycare.projectweb4.model.entity.PrescriptionItem;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.service.MedicineService;
import com.healthycare.projectweb4.service.PrescriptionItemService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired private MedicineService medicineService;
    @Autowired private PrescriptionItemService prescriptionItemService;

    private User requireAdmin(HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) return null;
        return user;
    }

    private Map<MedicalRecord, List<PrescriptionItem>> groupByRecord(List<PrescriptionItem> items) {
        Map<MedicalRecord, List<PrescriptionItem>> map = new LinkedHashMap<>();
        for (PrescriptionItem item : items) {
            map.computeIfAbsent(item.getMedicalRecord(), k -> new ArrayList<>()).add(item);
        }
        return map;
    }

    // ─── Medicines CRUD ───────────────────────────────────────────────────────

    @GetMapping("/medicines")
    public String listMedicines(@RequestParam(defaultValue = "") String keyword,
                                @RequestParam(defaultValue = "0") int page,
                                Model model, HttpSession session) {
        if (requireAdmin(session) == null) return "redirect:/login";
        Page<Medicine> medicinePage = medicineService.searchMedicines(keyword, page, 7);
        model.addAttribute("medicines", medicinePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", medicinePage.getTotalPages());
        model.addAttribute("keyword", keyword);
        model.addAttribute("pendingCount", prescriptionItemService.findPendingDispense().size());
        return "dashboard";
    }

    @GetMapping("/medicines/add")
    public String showAddForm(HttpSession session, Model model) {
        if (requireAdmin(session) == null) return "redirect:/login";
        model.addAttribute("medicineDTO", new MedicineDTO());
        return "medicine-form";
    }

    @PostMapping("/medicines/add")
    public String addMedicine(@ModelAttribute @Valid MedicineDTO dto, BindingResult br,
                              HttpSession session, Model model) {
        if (requireAdmin(session) == null) return "redirect:/login";
        if (br.hasErrors()) { model.addAttribute("medicineDTO", dto); return "medicine-form"; }
        medicineService.save(dto);
        return "redirect:/admin/medicines";
    }

    @GetMapping("/medicines/edit/{id}")
    public String showEditForm(@PathVariable Long id, HttpSession session, Model model) {
        if (requireAdmin(session) == null) return "redirect:/login";
        Medicine med = medicineService.findById(id);
        if (med == null) return "redirect:/admin/medicines";
        model.addAttribute("medicine", med);
        return "medicine-form";
    }

    @PostMapping("/medicines/edit/{id}")
    public String updateMedicine(@PathVariable Long id, @ModelAttribute @Valid MedicineDTO dto,
                                 BindingResult br, HttpSession session, Model model) {
        if (requireAdmin(session) == null) return "redirect:/login";
        if (br.hasErrors()) { model.addAttribute("medicine", medicineService.findById(id)); return "medicine-form"; }
        medicineService.update(id, dto);
        return "redirect:/admin/medicines";
    }

    @GetMapping("/medicines/delete/{id}")
    public String deleteMedicine(@PathVariable Long id, HttpSession session) {
        if (requireAdmin(session) == null) return "redirect:/login";
        medicineService.deleteById(id);
        return "redirect:/admin/medicines";
    }

    // ─── CORE-08: Cấp phát thuốc ─────────────────────────────────────────────

    @GetMapping("/dispense")
    public String dispenseList(HttpSession session, Model model) {
        User admin = requireAdmin(session);
        if (admin == null) return "redirect:/login";
        List<PrescriptionItem> pendingItems = prescriptionItemService.findPendingDispense();
        model.addAttribute("groupedOrders", groupByRecord(pendingItems));
        model.addAttribute("totalItems", pendingItems.size());
        model.addAttribute("user", admin);
        return "dispense-list";
    }

    @PostMapping("/dispense/record/{recordId}/confirm")
    public String confirmDispense(@PathVariable Long recordId, HttpSession session, RedirectAttributes ra) {
        User admin = requireAdmin(session);
        if (admin == null) return "redirect:/login";
        try {
            prescriptionItemService.dispenseByRecord(recordId, admin);
            ra.addFlashAttribute("success", "Đã cấp phát toàn bộ thuốc trong đơn thành công");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/dispense";
    }

    @PostMapping("/dispense/record/{recordId}/reject")
    public String rejectDispense(@PathVariable Long recordId,
                                 @RequestParam String rejectReason,
                                 HttpSession session, RedirectAttributes ra) {
        User admin = requireAdmin(session);
        if (admin == null) return "redirect:/login";
        try {
            prescriptionItemService.rejectByRecord(recordId, rejectReason, admin);
            ra.addFlashAttribute("success", "Đã từ chối đơn thuốc");
        } catch (IllegalStateException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/dispense";
    }
}