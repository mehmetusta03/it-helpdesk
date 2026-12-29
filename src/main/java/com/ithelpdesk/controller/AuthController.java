package com.ithelpdesk.controller;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Tag(name = "Kimlik Doğrulama")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    @Operation(summary = "Giriş sayfası")
    public String loginPage() {
        return "login";
    }

    /** Roles allowed for self-registration (MANAGER excluded). */
    private static final Role[] SELF_REGISTRATION_ROLES = {Role.EMPLOYEE, Role.TECHNICIAN};

    @GetMapping("/register")
    @Operation(summary = "Kayıt sayfası")
    public String registerPage(Model model) {
        model.addAttribute("roles", SELF_REGISTRATION_ROLES);
        return "register";
    }

    @PostMapping("/register")
    @Operation(summary = "Yeni kullanıcı kaydet",
            description = "Başarılıysa `/login`, kullanıcı adı alınmışsa hata mesajıyla `/register` sayfasına yönlendirir. "
                    + "MANAGER rolü yalnızca mevcut bir yönetici tarafından atanabilir.")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String fullName,
                           @RequestParam Role role,
                           RedirectAttributes redirectAttributes) {
        // Prevent self-registration as MANAGER
        if (role == Role.MANAGER) {
            redirectAttributes.addFlashAttribute("error",
                    "Manager role cannot be selected during self-registration. "
                            + "Contact an existing manager to be promoted.");
            return "redirect:/register";
        }
        try {
            userService.register(username, password, fullName, role);
            redirectAttributes.addFlashAttribute("success", "Kayıt başarılı! Giriş yapabilirsiniz.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/register";
        }
    }
}
