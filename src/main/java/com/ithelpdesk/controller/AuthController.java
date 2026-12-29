package com.ithelpdesk.controller;

import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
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
            description = "Hesap her zaman EMPLOYEE rolüyle açılır; diğer rolleri MANAGER verir. Başarılıysa `/login`, kullanıcı adı "
                    + "alınmışsa veya şifre 8 karakterden kısaysa hata mesajıyla `/register` sayfasına yönlendirir.")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String fullName,
                           RedirectAttributes redirectAttributes) {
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
