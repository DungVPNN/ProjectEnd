package com.healthycare.projectweb4.controller;

import com.healthycare.projectweb4.model.dto.UserDTO;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Controller
@RequestMapping("/")
public class HomeController {
    @Autowired
    private UserService userService;

    @GetMapping
    public String home() {
        return "home";
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("userDTO", new UserDTO());
        return "register";
    }

    @PostMapping("/register")
    public String processRegister(@ModelAttribute("userDTO") @Valid UserDTO userDTO,
                                  BindingResult br,
                                  Model model) {
        if (br.hasErrors()) {
            return "register";
        }
        try {
            userService.register(userDTO);
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "login";
    }

    @PostMapping("/login")
    public String processLogin(@RequestParam String email,
                               @RequestParam String password,
                               Model model,
                               HttpSession session) {
        try {
            User user = userService.login(email, password);
            session.setAttribute("loggedInUser", user);

            switch (user.getRole().toUpperCase()) {
                case "ADMIN":
                    return "redirect:/admin/medicines";
                case "DOCTOR":
                    return "redirect:/doctors";
                case "PATIENT":
                    return "redirect:/patients";
                default:
                    return "redirect:/login";
            }
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "login";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", user);
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@ModelAttribute("user") User updatedUser,
                                @RequestParam("imageFile") MultipartFile imageFile,
                                HttpSession session,
                                Model model) {
        User currentUser = (User) session.getAttribute("loggedInUser");
        if (currentUser == null) {
            return "redirect:/login";
        }

        try {
            currentUser = userService.updateProfile(currentUser, updatedUser, imageFile);
            session.setAttribute("loggedInUser", currentUser);
            model.addAttribute("user", currentUser);
            model.addAttribute("success", "Cập nhật thành công");
        } catch (IOException e) {
            model.addAttribute("error", "Không thể upload ảnh: " + e.getMessage());
        }

        return "profile";
    }

}
