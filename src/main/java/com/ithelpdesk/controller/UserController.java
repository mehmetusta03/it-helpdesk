package com.ithelpdesk.controller;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Tag(name = "Kullanıcılar")
@RequestMapping("/manager/users")
public class UserController {

    private final UserService userService;
    private final SessionRegistry sessionRegistry;

    public UserController(UserService userService, SessionRegistry sessionRegistry) {
        this.userService = userService;
        this.sessionRegistry = sessionRegistry;
    }

    @GetMapping
    @Operation(summary = "Kullanıcıları listele")
    public String listUsers(@AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("users", userService.getAll());
        model.addAttribute("roles", Role.values());
        model.addAttribute("currentUsername", principal.getUsername());
        return "users";
    }

    @PostMapping("/{id}/role")
    @Operation(summary = "Kullanıcının rolünü değiştir",
            description = "MANAGER kendi rolünü değiştiremez. Rolü değişen kullanıcının açık oturumları kapatılır.")
    public String changeRole(@PathVariable Long id, @RequestParam Role role,
                             @AuthenticationPrincipal UserDetails principal,
                             RedirectAttributes redirectAttributes) {
        try {
            User changed = userService.changeRole(id, role, principal.getUsername());
            endSessions(changed.getUsername());
            redirectAttributes.addFlashAttribute("success",
                    changed.getFullName() + " artık " + role + " rolünde.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manager/users";
    }

    /** A session keeps the role it was opened with, so the user has to sign in again. */
    private void endSessions(String username) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails details
                        && details.getUsername().equals(username))
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }
}
