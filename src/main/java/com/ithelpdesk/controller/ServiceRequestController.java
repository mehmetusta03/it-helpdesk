package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.service.AuditLogService;
import com.ithelpdesk.service.CommentService;
import com.ithelpdesk.service.ServiceRequestService;
import com.ithelpdesk.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/requests")
public class ServiceRequestController {

    private final ServiceRequestService requestService;
    private final UserService userService;
    private final AuditLogService auditLogService;
    private final CommentService commentService;

    public ServiceRequestController(ServiceRequestService requestService,
                                     UserService userService,
                                     AuditLogService auditLogService,
                                     CommentService commentService) {
        this.requestService = requestService;
        this.userService = userService;
        this.auditLogService = auditLogService;
        this.commentService = commentService;
    }

    // --- Create ---

    @GetMapping("/new")
    public String newRequestForm(Model model) {
        model.addAttribute("categories", RequestCategory.values());
        model.addAttribute("priorities", Priority.values());
        return "request-form";
    }

    @PostMapping("/new")
    public String createRequest(@RequestParam String description,
                                 @RequestParam RequestCategory category,
                                 @RequestParam Priority priority,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        User requester = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        requestService.createRequest(description, category, priority, requester);
        redirectAttributes.addFlashAttribute("success", "Talep başarıyla oluşturuldu.");
        return "redirect:/dashboard";
    }

    // --- Detail ---

    @GetMapping("/{id}")
    public String requestDetail(@PathVariable Long id,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 Model model) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        ServiceRequest request = requestService.getById(id);

        model.addAttribute("request", request);
        model.addAttribute("user", user);
        model.addAttribute("statuses", RequestStatus.values());
        model.addAttribute("auditLogs", auditLogService.getLogsForEntity("ServiceRequest", id));
        model.addAttribute("comments", commentService.getCommentsForRequest(request, user.getRole()));

        if (user.getRole() == Role.MANAGER) {
            model.addAttribute("technicians", userService.getTechnicians());
        }

        return "request-detail";
    }

    // --- Status Change ---

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id,
                                @RequestParam RequestStatus status,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        try {
            requestService.changeStatus(id, status, user.getRole(), user);
            redirectAttributes.addFlashAttribute("success", "Durum güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }

    // --- Assign Technician ---

    @PostMapping("/{id}/assign")
    public String assignTechnician(@PathVariable Long id,
                                    @RequestParam Long technicianId,
                                    @AuthenticationPrincipal UserDetails userDetails,
                                    RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        try {
            requestService.assignTechnician(id, technicianId, user.getRole(), user);
            redirectAttributes.addFlashAttribute("success", "Teknisyen atandı.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }

    // --- Comments ---

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable Long id,
                              @RequestParam String content,
                              @RequestParam(required = false, defaultValue = "false") boolean internal,
                              @AuthenticationPrincipal UserDetails userDetails,
                              RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        ServiceRequest request = requestService.getById(id);
        try {
            commentService.addComment(request, user, content, internal);
            redirectAttributes.addFlashAttribute("success",
                    internal ? "Dahili not eklendi." : "Yorum eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }

    @PostMapping("/{rid}/comments/{cid}/delete")
    public String deleteComment(@PathVariable Long rid,
                                 @PathVariable Long cid,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        try {
            commentService.deleteComment(cid, user);
            redirectAttributes.addFlashAttribute("success", "Yorum silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + rid;
    }

    // --- Resolution Notes ---

    @PostMapping("/{id}/resolve")
    public String addResolutionNotes(@PathVariable Long id,
                                      @RequestParam String resolutionNotes,
                                      RedirectAttributes redirectAttributes) {
        requestService.addResolutionNotes(id, resolutionNotes);
        redirectAttributes.addFlashAttribute("success", "Çözüm notu eklendi.");
        return "redirect:/requests/" + id;
    }
}
