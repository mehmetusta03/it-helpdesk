package com.ithelpdesk.controller;

import com.ithelpdesk.model.User;
import com.ithelpdesk.service.NotificationService;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Tag(name = "Bildirimler")
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService,
                                   UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Bildirimleri listele")
    public String listNotifications(@AuthenticationPrincipal UserDetails userDetails,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size,
                                     Model model) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        model.addAttribute("notifications", notificationService.getNotificationsForUserPaged(user, PageRequest.of(page, size)));
        model.addAttribute("unreadCount", notificationService.getUnreadCount(user));
        model.addAttribute("user", user);
        return "notifications";
    }

    @PostMapping("/email")
    @Operation(summary = "Bildirim e-postasını kaydet",
            description = "Boş değer adresi kaldırır ve e-posta gönderimini durdurur.")
    public String updateEmail(@AuthenticationPrincipal UserDetails principal, @RequestParam String email,
                              RedirectAttributes redirectAttributes) {
        try {
            userService.updateNotificationEmail(principal.getUsername(), email.strip());
            redirectAttributes.addFlashAttribute("success", "E-posta tercihiniz kaydedildi.");
        } catch (ConstraintViolationException ex) {
            redirectAttributes.addFlashAttribute("error", "Geçerli bir e-posta adresi girin.");
        }
        return "redirect:/notifications";
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Bildirimi okundu işaretle")
    public String markAsRead(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails principal,
                             RedirectAttributes redirectAttributes) {
        User recipient = userService.findByUsername(principal.getUsername()).orElseThrow();
        try {
            notificationService.markAsRead(id, recipient);
            redirectAttributes.addFlashAttribute("success", "Bildirim okundu olarak işaretlendi.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    @Operation(summary = "Tüm bildirimleri okundu işaretle")
    public String markAllAsRead(@AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        notificationService.markAllAsRead(user);
        redirectAttributes.addFlashAttribute("success", "Tüm bildirimler okundu olarak işaretlendi.");
        return "redirect:/notifications";
    }

    @PostMapping("/{id}/delete")
    @Operation(summary = "Bildirimi sil")
    public String deleteNotification(@PathVariable Long id,
                                     @AuthenticationPrincipal UserDetails principal,
                                     RedirectAttributes redirectAttributes) {
        User recipient = userService.findByUsername(principal.getUsername()).orElseThrow();
        try {
            notificationService.deleteNotification(id, recipient);
            redirectAttributes.addFlashAttribute("success", "Bildirim silindi.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/notifications";
    }
}
