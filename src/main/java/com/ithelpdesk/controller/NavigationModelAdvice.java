package com.ithelpdesk.controller;

import com.ithelpdesk.service.NotificationService;
import com.ithelpdesk.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Supplies the shared navbar (fragments/layout.html) with the signed-in user and unread count,
 * so every page shows the same menu without each controller repeating the lookup.
 */
@ControllerAdvice(basePackageClasses = NavigationModelAdvice.class)
public class NavigationModelAdvice {

    // Optional: @WebMvcTest slices load this advice without the service layer.
    private final ObjectProvider<UserService> userService;
    private final ObjectProvider<NotificationService> notificationService;

    public NavigationModelAdvice(ObjectProvider<UserService> userService,
                                 ObjectProvider<NotificationService> notificationService) {
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void addNavigation(@AuthenticationPrincipal UserDetails principal, HttpServletRequest request,
                              Model model) {
        // POST handlers only redirect; skip the queries there.
        UserService users = userService.getIfAvailable();
        NotificationService notifications = notificationService.getIfAvailable();
        if (principal == null || users == null || notifications == null || !"GET".equals(request.getMethod())) {
            return;
        }
        users.findByUsername(principal.getUsername()).ifPresent(user -> {
            model.addAttribute("navUser", user);
            model.addAttribute("navUnreadCount", notifications.getUnreadCount(user));
        });
    }
}
