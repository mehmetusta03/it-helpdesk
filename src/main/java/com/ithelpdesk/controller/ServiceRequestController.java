package com.ithelpdesk.controller;

import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.*;
import com.ithelpdesk.service.AuditLogService;
import com.ithelpdesk.service.CommentService;
import com.ithelpdesk.service.ServiceRequestService;
import com.ithelpdesk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.dao.OptimisticLockingFailureException;
import jakarta.persistence.OptimisticLockException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Tag(name = "Talepler")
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
    @Operation(summary = "Yeni talep formu")
    public String newRequestForm(Model model) {
        model.addAttribute("categories", RequestCategory.values());
        model.addAttribute("priorities", Priority.values());
        return "request-form";
    }

    @PostMapping("/new")
    @Operation(summary = "Talep oluştur",
            description = "Talep OPEN durumunda açılır; SLA son tarihi önceliğe göre hesaplanır.")
    public String createRequest(@RequestParam String description,
                                 @RequestParam RequestCategory category,
                                 @RequestParam Priority priority,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        if (description == null || description.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Talep açıklaması boş olamaz.");
            return "redirect:/requests/new";
        }
        User requester = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        requestService.createRequest(description.strip(), category, priority, requester);
        redirectAttributes.addFlashAttribute("success", "Talep başarıyla oluşturuldu.");
        return "redirect:/dashboard";
    }

    // --- Detail ---

    @GetMapping("/{id}")
    @Operation(summary = "Talep detayı",
            description = "EMPLOYEE yalnızca kendi talebini açabilir. Dahili notlar EMPLOYEE rolüne gösterilmez.")
    public String requestDetail(@PathVariable Long id,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 Model model) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        ServiceRequest request = requestService.getVisibleTo(id, user);

        model.addAttribute("request", request);
        model.addAttribute("user", user);
        model.addAttribute("statuses", requestService.getAvailableTransitions(request, user));
        model.addAttribute("reopenHint", requestService.getReopenHint(request, user));
        model.addAttribute("canWriteResolution", requestService.mayWriteResolution(request, user));
        model.addAttribute("auditLogs", auditLogService.getLogsForEntity("ServiceRequest", id));
        model.addAttribute("comments", commentService.getCommentsForRequest(request, user.getRole()));

        if (user.getRole() == Role.MANAGER) {
            model.addAttribute("technicians", userService.getTechnicians());
            model.addAttribute("priorities", Priority.values());
        }

        return "request-detail";
    }

    // --- Status Change ---

    @PostMapping("/{id}/status")
    @Operation(summary = "Talep durumunu değiştir",
            description = "Geçerli geçişler: OPEN → IN_PROGRESS → RESOLVED → CLOSED veya REOPENED; REOPENED → IN_PROGRESS. "
                    + "IN_PROGRESS ve RESOLVED yalnızca atanan teknisyene, CLOSED ve REOPENED yalnızca talebi açana açıktır; "
                    + "MANAGER hepsini yapabilir. 3 kez yeniden açılan talebi yalnızca MANAGER yeniden açabilir.")
    public String changeStatus(@PathVariable Long id,
                                @RequestParam RequestStatus status,
                                @RequestParam(required = false) Long version,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        try {
            if (version == null) {
                requestService.changeStatus(id, status, user.getRole(), user);
            } else {
                requestService.changeStatus(id, status, user.getRole(), user, version);
            }
            redirectAttributes.addFlashAttribute("success", "Durum güncellendi.");
        } catch (OptimisticLockingFailureException | OptimisticLockException e) {
            redirectAttributes.addFlashAttribute("error", "Talep bu sırada değişti, sayfayı yenileyin.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }

    // --- Assign Technician ---

    @PostMapping("/{id}/assign")
    @Operation(summary = "Teknisyen ata",
            description = "Yalnızca MANAGER atayabilir; seçilen kullanıcı TECHNICIAN rolünde olmalıdır.")
    public String assignTechnician(@PathVariable Long id,
                                    @Parameter(description = "Atanacak teknisyenin kullanıcı numarası") @RequestParam Long technicianId,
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

    // --- Priority ---

    @PostMapping("/{id}/priority")
    @Operation(summary = "Önceliği değiştir",
            description = "Yalnızca MANAGER. KEEP son tarihi değiştirmez; RESTART süreyi yeni önceliğe göre şimdi baştan başlatır.")
    public String changePriority(@PathVariable Long id,
                                 @RequestParam Priority priority,
                                 @Parameter(description = "KEEP veya RESTART") @RequestParam(defaultValue = "KEEP") DeadlineChoice deadline,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        try {
            requestService.changePriority(id, priority, deadline, user);
            redirectAttributes.addFlashAttribute("success", deadline == DeadlineChoice.RESTART
                    ? "Öncelik güncellendi, süre yeniden başladı." : "Öncelik güncellendi, son tarih aynı kaldı.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }

    // --- Comments ---

    @PostMapping("/{id}/comments")
    @Operation(summary = "Yorum veya dahili not ekle",
            description = "Dahili notu yalnızca TECHNICIAN ve MANAGER ekleyebilir.")
    public String addComment(@PathVariable Long id,
                              @RequestParam String content,
                              @Parameter(description = "true ise dahili not olarak kaydedilir") @RequestParam(required = false, defaultValue = "false") boolean internal,
                              @AuthenticationPrincipal UserDetails userDetails,
                              RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        ServiceRequest request = requestService.getVisibleTo(id, user);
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
    @Operation(summary = "Yorumu sil",
            description = "Yalnızca yorumu yazan kişi veya MANAGER silebilir.")
    public String deleteComment(@Parameter(description = "Talep numarası") @PathVariable Long rid,
                                 @Parameter(description = "Yorum numarası") @PathVariable Long cid,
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
    @Operation(summary = "Çözüm notu ekle",
            description = "Yalnızca atanan teknisyen ve MANAGER çözüm notu ekleyebilir.")
    public String addResolutionNotes(@PathVariable Long id,
                                      @RequestParam String resolutionNotes,
                                      @AuthenticationPrincipal UserDetails userDetails,
                                      RedirectAttributes redirectAttributes) {
        User user = userService.findByUsername(userDetails.getUsername()).orElseThrow();
        try {
            requestService.addResolutionNotes(id, resolutionNotes, user);
            redirectAttributes.addFlashAttribute("success", "Çözüm notu eklendi.");
        } catch (UnauthorizedActionException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }
}
