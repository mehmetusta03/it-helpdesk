package com.ithelpdesk.controller;

import com.ithelpdesk.model.User;
import com.ithelpdesk.service.NotificationService;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Tag(name = "Profil")
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;
    private final NotificationService notificationService;

    public ProfileController(UserService userService, NotificationService notificationService) {
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Profil sayfası")
    public String profile(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userService.findByUsername(principal.getUsername()).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("unreadNotificationCount", notificationService.getUnreadCount(user));
        model.addAttribute("minPasswordLength", UserService.MIN_PASSWORD_LENGTH);
        return "profile";
    }

    @PostMapping
    @Operation(summary = "Profil bilgilerini güncelle",
            description = "Ad soyad boş olamaz. E-posta boş bırakılabilir, doluysa geçerli biçimde olmalıdır.")
    public String updateProfile(@AuthenticationPrincipal UserDetails principal,
                                @RequestParam String fullName,
                                @RequestParam(defaultValue = "") String email,
                                @RequestParam(defaultValue = "false") boolean emailNotificationsEnabled,
                                RedirectAttributes redirectAttributes) {
        try {
            userService.updateProfile(principal.getUsername(), fullName.strip(), email.strip(),
                    emailNotificationsEnabled);
            redirectAttributes.addFlashAttribute("success", "Profil bilgileriniz güncellendi.");
        } catch (ConstraintViolationException ex) {
            redirectAttributes.addFlashAttribute("error",
                    "Ad soyad boş olamaz ve e-posta adresi geçerli olmalıdır.");
        }
        return "redirect:/profile";
    }

    @PostMapping("/password")
    @Operation(summary = "Şifre değiştir",
            description = "Yeni şifre en az 8 karakter olmalı, tekrarıyla eşleşmeli ve mevcut şifreden farklı olmalıdır.")
    public String changePassword(@AuthenticationPrincipal UserDetails principal,
                                 @RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes redirectAttributes) {
        try {
            userService.changePassword(principal.getUsername(), currentPassword, newPassword, confirmPassword);
            redirectAttributes.addFlashAttribute("success", "Şifreniz başarıyla değiştirildi.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("passwordError", ex.getMessage());
        }
        return "redirect:/profile#password";
    }
}
