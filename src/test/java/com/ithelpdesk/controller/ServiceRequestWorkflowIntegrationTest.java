package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.*;
import com.ithelpdesk.service.ReportingService;
import com.ithelpdesk.service.SlaNotificationScheduler;
import com.ithelpdesk.service.ServiceRequestService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ServiceRequestWorkflowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired ServiceRequestService service;
    @Autowired AuditLogRepository audit;
    @Autowired NotificationRepository notifications;
    @Autowired CommentRepository comments;
    @Autowired EntityManager entityManager;

    private User employee;
    private User technician;
    private User manager;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("flow.employee", "test-pass", "Request Owner", Role.EMPLOYEE));
        technician = users.save(new User("flow.tech", "test-pass", "Support Tech", Role.TECHNICIAN));
        manager = users.save(new User("flow.manager", "test-pass", "Team Lead", Role.MANAGER));
    }

    private RequestPostProcessor asUser(User actor) {
        return user(actor.getUsername()).roles(actor.getRole().name());
    }

    private Long openRequest() {
        return service.createRequest("Printer offline", RequestCategory.HARDWARE, Priority.HIGH, employee).getId();
    }

    @Test
    void employeeCreatesRequestAndManagerAssignsItWithAuditAndNotifications() throws Exception {
        mvc.perform(get("/requests/new").with(asUser(employee)))
                .andExpect(status().isOk()).andExpect(model().attributeExists("categories", "priorities"));
        mvc.perform(post("/requests/new").with(asUser(employee)).with(csrf())
                        .param("description", "VPN unavailable").param("category", "NETWORK").param("priority", "HIGH"))
                .andExpect(redirectedUrl("/dashboard")).andExpect(flash().attributeExists("success"));
        ServiceRequest request = requests.findByRequester(employee).get(0);
        Long id = request.getId();
        assertThat(request.getSlaDeadline()).isAfter(request.getCreatedAt());

        mvc.perform(post("/requests/{id}/assign", id).with(asUser(manager)).with(csrf())
                        .param("technicianId", technician.getId().toString()))
                .andExpect(redirectedUrl("/requests/" + id)).andExpect(flash().attributeExists("success"));

        entityManager.flush();
        entityManager.clear();
        assertThat(requests.findById(id).orElseThrow().getAssignedTechnician().getId()).isEqualTo(technician.getId());
        assertThat(audit.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("ServiceRequest", id))
                .extracting(AuditLog::getAction)
                .containsExactlyInAnyOrder(AuditAction.REQUEST_CREATED, AuditAction.TECHNICIAN_ASSIGNED);
        assertThat(notifications.findByRecipientAndTypeOrderByCreatedAtDesc(technician, NotificationType.TECHNICIAN_ASSIGNED))
                .extracting(n -> n.getRelatedRequest().getId()).containsExactly(id);
        mvc.perform(get("/requests/{id}", id).with(asUser(manager)))
                .andExpect(status().isOk()).andExpect(model().attributeExists("technicians"))
                .andExpect(content().string(containsString("VPN unavailable")));
    }

    @Test
    void technicianResolvesRequestAndEmployeeReopensItWithFreshSlaState() throws Exception {
        Long id = openRequest();
        service.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        changeStatus(id, technician, RequestStatus.IN_PROGRESS);
        mvc.perform(post("/requests/{id}/resolve", id).with(asUser(technician)).with(csrf())
                        .param("resolutionNotes", "Replaced cable"))
                .andExpect(redirectedUrl("/requests/" + id)).andExpect(flash().attributeExists("success"));
        changeStatus(id, technician, RequestStatus.RESOLVED);
        entityManager.flush();
        entityManager.clear();
        ServiceRequest resolved = requests.findById(id).orElseThrow();
        assertThat(resolved.getResolvedAt()).isNotNull();
        assertThat(resolved.getSlaStatus()).isEqualTo(SlaStatus.MET);
        assertThat(resolved.getResolutionNotes()).isEqualTo("Replaced cable");

        changeStatus(id, employee, RequestStatus.REOPENED);
        entityManager.flush();
        entityManager.clear();
        ServiceRequest reopened = requests.findById(id).orElseThrow();
        assertThat(reopened.getStatus()).isEqualTo(RequestStatus.REOPENED);
        assertThat(reopened.getResolvedAt()).isNull();
        assertThat(reopened.getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(audit.findByActionOrderByPerformedAtDesc(AuditAction.REQUEST_REOPENED))
                .extracting(AuditLog::getEntityId).containsExactly(id);
    }

    private void changeStatus(Long id, User actor, RequestStatus status) throws Exception {
        mvc.perform(post("/requests/{id}/status", id).with(asUser(actor)).with(csrf())
                        .param("status", status.name()))
                .andExpect(redirectedUrl("/requests/" + id)).andExpect(flash().attributeExists("success"));
    }

    @Test
    void employeeCannotAssignATechnicianOrTriggerAssignmentNotifications() throws Exception {
        Long id = openRequest();
        mvc.perform(post("/requests/{id}/assign", id).with(asUser(employee)).with(csrf())
                        .param("technicianId", technician.getId().toString()))
                .andExpect(redirectedUrl("/requests/" + id)).andExpect(flash().attributeExists("error"));
        assertThat(service.getById(id).getAssignedTechnician()).isNull();
        assertThat(audit.countByAction(AuditAction.TECHNICIAN_ASSIGNED)).isZero();
        assertThat(notifications.findByRecipientOrderByCreatedAtDesc(technician)).isEmpty();
    }

    @Test
    void employeeCannotStartWorkOrGenerateStatusChangeEvents() throws Exception {
        Long id = openRequest();
        mvc.perform(post("/requests/{id}/status", id).with(asUser(employee)).with(csrf())
                        .param("status", "IN_PROGRESS"))
                .andExpect(redirectedUrl("/requests/" + id)).andExpect(flash().attributeExists("error"));
        assertThat(requests.findById(id).orElseThrow().getStatus()).isEqualTo(RequestStatus.OPEN);
        assertThat(audit.countByAction(AuditAction.STATUS_CHANGED)).isZero();
        assertThat(notifications.findByRecipientOrderByCreatedAtDesc(employee)).isEmpty();
    }

    @Test
    void internalNotesStayOutOfEmployeeViewAndOnlyTheAuthorOrManagerCanDeleteThem() throws Exception {
        Long id = openRequest();
        mvc.perform(post("/requests/{id}/comments", id).with(asUser(technician)).with(csrf())
                        .param("content", "Private diagnostic").param("internal", "true"))
                .andExpect(flash().attributeExists("success"));
        Long noteId = comments.findAll().get(0).getId();
        mvc.perform(get("/requests/{id}", id).with(asUser(technician)))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Private diagnostic")));
        mvc.perform(get("/requests/{id}", id).with(asUser(employee)))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString("Private diagnostic"))));
        mvc.perform(post("/requests/{id}/comments/{cid}/delete", id, noteId).with(asUser(employee)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        assertThat(comments.existsById(noteId)).isTrue();
        mvc.perform(post("/requests/{id}/comments/{cid}/delete", id, noteId).with(asUser(manager)).with(csrf()))
                .andExpect(flash().attributeExists("success"));
        assertThat(comments.existsById(noteId)).isFalse();
    }

    @Test
    void twoSlaRefreshesSendOneBreachAndBulkReadKeepsTheRequesterInboxIntact() throws Exception {
        ServiceRequest request = service.getById(openRequest());
        service.assignTechnician(request.getId(), technician.getId(), Role.MANAGER, manager);
        request.setCreatedAt(request.getCreatedAt().minusDays(2));
        request.setSlaDeadline(request.getCreatedAt().plusHours(8));
        SlaNotificationScheduler scheduler = new SlaNotificationScheduler(service);
        scheduler.refresh();
        scheduler.refresh();
        entityManager.flush();
        entityManager.clear();

        assertThat(notifications.findByRecipientAndTypeOrderByCreatedAtDesc(technician, NotificationType.SLA_BREACHED))
                .extracting(Notification::getType).containsExactly(NotificationType.SLA_BREACHED);
        mvc.perform(get("/notifications").with(asUser(technician)))
                .andExpect(status().isOk()).andExpect(model().attribute("unreadCount", 2L));
        mvc.perform(post("/notifications/read-all").with(asUser(technician)).with(csrf()))
                .andExpect(redirectedUrl("/notifications"));
        assertThat(notifications.findByRecipientOrderByCreatedAtDesc(technician))
                .hasSize(2).allSatisfy(item -> {
                    assertThat(item.isRead()).isTrue();
                    assertThat(item.getReadAt()).isNotNull();
                });
        assertThat(notifications.findByRecipientOrderByCreatedAtDesc(employee))
                .extracting(Notification::isRead).containsExactly(false);
    }

    @Test
    void publicCommentNotifiesTheOtherParticipantAndCanBeDeletedByItsAuthor() throws Exception {
        Long id = openRequest();
        service.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        String message = "Check the print queue. ".repeat(5);
        mvc.perform(post("/requests/{id}/comments", id).with(asUser(employee)).with(csrf())
                        .param("content", message))
                .andExpect(flash().attributeExists("success"));
        assertThat(notifications.findByRecipientAndTypeOrderByCreatedAtDesc(employee, NotificationType.COMMENT_ADDED))
                .isEmpty();
        assertThat(notifications.findByRecipientAndTypeOrderByCreatedAtDesc(technician, NotificationType.COMMENT_ADDED))
                .singleElement().satisfies(item -> assertThat(item.getMessage())
                        .endsWith(message.substring(0, 80) + "..."));
        Long commentId = comments.findAll().get(0).getId();
        mvc.perform(post("/requests/{id}/comments/{cid}/delete", id, commentId).with(asUser(employee)).with(csrf()))
                .andExpect(flash().attributeExists("success"));
        assertThat(comments.existsById(commentId)).isFalse();
    }

    @Test
    void managerCanEscalateActiveBreachesAndCheckWorkloadAndSlaMetrics() throws Exception {
        ServiceRequest atRisk = service.getById(openRequest());
        atRisk.setSlaStatus(SlaStatus.BREACHED);
        atRisk.setAssignedTechnician(technician);
        ServiceRequest closed = service.getById(openRequest());
        closed.setStatus(RequestStatus.CLOSED);
        closed.setAssignedTechnician(technician);
        closed.setResolvedAt(closed.getCreatedAt().plusHours(2));
        closed.setClosedAt(closed.getCreatedAt().plusHours(3));
        closed.setSlaStatus(SlaStatus.MET);

        mvc.perform(post("/manager/reports/escalation/run").with(asUser(manager)).with(csrf()))
                .andExpect(redirectedUrl("/manager/reports")).andExpect(flash().attributeExists("success"));
        assertThat(atRisk.getPriority()).isEqualTo(Priority.CRITICAL);
        assertThat(closed.getPriority()).isEqualTo(Priority.HIGH);
        var result = mvc.perform(get("/manager/reports").with(asUser(manager)))
                .andExpect(status().isOk()).andExpect(model().attributeExists("summary", "escalationAlerts"))
                .andExpect(content().string(containsString("width: 50%")))
                .andReturn();
        var summary = (ReportingService.DashboardSummary) result.getModelAndView().getModel().get("summary");
        assertThat(summary.technicianWorkload()).containsOnlyKeys(technician.getFullName())
                .containsEntry(technician.getFullName(), 1L);
        assertThat(summary.slaBreachedCount()).isEqualTo(1);
        assertThat(summary.slaCompliancePercent()).isEqualTo(100);
        assertThat(summary.averageCycleTimeHours()).isEqualTo(2);
        assertThat(summary.averageLeadTimeHours()).isEqualTo(3);
        mvc.perform(get("/manager/reports/audit").with(asUser(manager)))
                .andExpect(status().isOk()).andExpect(content().string(containsString("PRIORITY_ESCALATED")));
    }
}
