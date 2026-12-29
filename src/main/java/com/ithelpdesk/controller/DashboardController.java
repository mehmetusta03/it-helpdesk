package com.ithelpdesk.controller;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.service.NotificationService;
import com.ithelpdesk.service.ServiceRequestService;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@Tag(name = "Panolar")
public class DashboardController {

    private final ServiceRequestService requestService;
    private final UserService userService;
    private final NotificationService notificationService;

    public DashboardController(ServiceRequestService requestService,
                                UserService userService,
                                NotificationService notificationService) {
        this.requestService = requestService;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    private static final int MAX_PAGE_SIZE = 50;

    @GetMapping("/dashboard")
    @Operation(summary = "Role göre ana sayfa",
            description = "EMPLOYEE kendi taleplerini, TECHNICIAN kendisine atananları, MANAGER tüm talepleri görür.")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow();

        model.addAttribute("user", user);
        model.addAttribute("board", requestService.getKanbanBoard(user));
        model.addAttribute("unreadNotificationCount", notificationService.getUnreadCount(user));

        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int safePage = Math.max(0, page);
        PageRequest pageRequest = PageRequest.of(safePage, safeSize);

        if (user.getRole() == Role.EMPLOYEE) {
            model.addAttribute("myRequests", requestService.getByRequesterPaged(user, pageRequest));
        } else if (user.getRole() == Role.TECHNICIAN) {
            model.addAttribute("assignedRequests", requestService.getByAssignedTechnicianPaged(user, pageRequest));
        } else if (user.getRole() == Role.MANAGER) {
            model.addAttribute("allRequests", requestService.getAllPaged(pageRequest));
            model.addAttribute("technicians", userService.getTechnicians());
        }

        return "dashboard";
    }

    @GetMapping("/kanban")
    @Operation(summary = "Kanban panosu",
            description = "Talepleri durum sütunlarına göre gösterir. EMPLOYEE yalnızca kendi taleplerini görür.")
    public String kanbanBoard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow();

        model.addAttribute("user", user);
        model.addAttribute("board", requestService.getKanbanBoard(user));
        return "kanban";
    }
}
