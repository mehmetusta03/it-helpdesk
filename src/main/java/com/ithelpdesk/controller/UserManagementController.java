package com.ithelpdesk.controller;

import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Access is limited to managers by the /manager/** rule in SecurityConfig. */
@Controller
@Tag(name = "Kullanıcılar")
@RequestMapping("/manager/users")
public class UserManagementController {

    private final UserService userService;

    public UserManagementController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Kullanıcı listesi")
    public String users(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        model.addAttribute("user", userService.findByUsername(userDetails.getUsername()).orElseThrow());
        model.addAttribute("users", userService.getAll());
        model.addAttribute("roles", Role.values());
        return "users";
    }

    @PostMapping("/{id}/role")
    @Operation(summary = "Kullanıcının rolünü değiştir",
            description = "Yönetici kendi rolünü değiştiremez. Kapanmamış talebi olan teknisyenin rolü değiştirilemez.")
    public String changeRole(@Parameter(description = "Kullanıcı numarası") @PathVariable Long id,
                             @RequestParam Role role,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        User manager = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        try {
            User changed = userService.changeRole(id, role, manager);
            redirectAttributes.addFlashAttribute("success",
                    changed.getFullName() + " kullanıcısının rolü güncellendi. Kişi yeniden giriş yapmalıdır.");
        } catch (IllegalArgumentException | UnauthorizedActionException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manager/users";
    }
}
