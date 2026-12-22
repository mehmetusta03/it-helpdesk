package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.service.AuditLogService;
import com.ithelpdesk.service.EscalationService;
import com.ithelpdesk.service.ReportingService;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Tag(name = "Raporlar")
@RequestMapping("/manager/reports")
public class ReportController {

    private final ReportingService reportingService;
    private final AuditLogService auditLogService;
    private final EscalationService escalationService;
    private final UserService userService;

    public ReportController(ReportingService reportingService,
                            AuditLogService auditLogService,
                            EscalationService escalationService,
                            UserService userService) {
        this.reportingService = reportingService;
        this.auditLogService = auditLogService;
        this.escalationService = escalationService;
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Rapor sayfası",
            description = "KPI kartları, akış metrikleri ve SLA uyumu.")
    public String reportsDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();

        ReportingService.DashboardSummary summary = reportingService.getDashboardSummary();

        model.addAttribute("user", user);
        model.addAttribute("summary", summary);
        model.addAttribute("escalationAlerts", escalationService.getRequestsNeedingManagerAttention());

        return "reports";
    }

    @GetMapping("/audit")
    @Operation(summary = "Audit log kayıtları")
    public String auditLog(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();

        model.addAttribute("user", user);
        model.addAttribute("auditLogs", auditLogService.getAll());

        return "audit-log";
    }

    @PostMapping("/escalation/run")
    @Operation(summary = "Eskalasyon kontrolünü çalıştır",
            description = "SLA riski veya ihlali olan uygun taleplerin önceliğini bir seviye yükseltir.")
    public String runEscalation(@AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        User manager = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        int escalatedCount = escalationService.runEscalationCheck(manager);
        redirectAttributes.addFlashAttribute("success",
                escalatedCount + " talep otomatik olarak öncelik yükseltildi.");
        return "redirect:/manager/reports";
    }
}
