package com.ithelpdesk.controller;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.stereotype.Controller;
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

    @GetMapping("/register")
    @Operation(summary = "Kayıt sayfası")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    @Operation(summary = "Yeni kullanıcı kaydet",
            description = "Hesap her zaman EMPLOYEE rolüyle açılır; şifre en az 8 karakter olmalıdır. Başarılıysa `/login`, "
                    + "değilse hata mesajıyla `/register` sayfasına yönlendirir.")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String fullName,
                           @Parameter(description = "Gönderilmesi gerekmez; EMPLOYEE dışındaki değerler reddedilir")
                           @RequestParam(required = false) Role role,
                           RedirectAttributes redirectAttributes) {
        // The form has no role field: another role can only come from a forged request.
        if (role != null && role != Role.EMPLOYEE) {
            redirectAttributes.addFlashAttribute("error",
                    role + " role cannot be selected during self-registration. "
                            + "Contact an existing manager to be promoted.");
            return "redirect:/register";
        }
        try {
            userService.register(username, password, fullName);
            redirectAttributes.addFlashAttribute("success", "Kayıt başarılı! Giriş yapabilirsiniz.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/register";
        }
    }
}
