package com.ithelpdesk.controller;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.service.ServiceRequestService;
import com.ithelpdesk.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final ServiceRequestService requestService;
    private final UserService userService;

    public DashboardController(ServiceRequestService requestService, UserService userService) {
        this.requestService = requestService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow();

        model.addAttribute("user", user);
        model.addAttribute("board", requestService.getKanbanBoard());

        if (user.getRole() == Role.EMPLOYEE) {
            model.addAttribute("myRequests", requestService.getByRequester(user));
        } else if (user.getRole() == Role.TECHNICIAN) {
            model.addAttribute("assignedRequests", requestService.getByAssignedTechnician(user));
        } else if (user.getRole() == Role.MANAGER) {
            model.addAttribute("allRequests", requestService.getAll());
            model.addAttribute("technicians", userService.getTechnicians());
        }

        return "dashboard";
    }

    @GetMapping("/kanban")
    public String kanbanBoard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow();

        model.addAttribute("user", user);
        model.addAttribute("board", requestService.getKanbanBoard());
        return "kanban";
    }
}
