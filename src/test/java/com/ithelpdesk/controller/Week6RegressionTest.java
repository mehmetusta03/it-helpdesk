package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.NotificationRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.NotificationService;
import com.ithelpdesk.service.ServiceRequestService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Week6RegressionTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired NotificationRepository notifications;
    @Autowired ServiceRequestRepository requests;
    @Autowired NotificationService notificationService;
    @Autowired ServiceRequestService requestService;
    @Autowired EntityManager em;

    private User owner, technician, manager;

    @BeforeEach
    void setUp() {
        owner = users.save(new User("reg.owner", "test-pass", "Owner", Role.EMPLOYEE));
        technician = users.save(new User("reg.tech", "test-pass", "Tech", Role.TECHNICIAN));
        manager = users.save(new User("reg.manager", "test-pass", "Manager", Role.MANAGER));
    }

    private RequestPostProcessor as(User actor) {
        return user(actor.getUsername()).roles(actor.getRole().name());
    }

    private Long notification(User recipient) {
        return notificationService.createNotification(NotificationType.STATUS_CHANGED,
                "Regression fixture", "Synthetic message", recipient, null).getId();
    }

    private Notification reloadNotification(Long id) {
        em.flush(); em.clear();
        return notifications.findById(id).orElseThrow();
    }

    @Test
    void anotherUserCannotMarkNotificationRead() throws Exception {
        Long id = notification(owner);
        mvc.perform(post("/notifications/{id}/read", id).with(as(technician)).with(csrf()))
                .andExpect(redirectedUrl("/notifications")).andExpect(flash().attributeExists("error"));
        Notification value = reloadNotification(id);
        assertThat(value.isRead()).isFalse();
        assertThat(value.getReadAt()).isNull();
    }

    @Test
    void evenManagerCannotDeleteSomeoneElsesNotification() throws Exception {
        Long id = notification(owner);
        mvc.perform(post("/notifications/{id}/delete", id).with(as(manager)).with(csrf()))
                .andExpect(redirectedUrl("/notifications")).andExpect(flash().attributeExists("error"));
        assertThat(reloadNotification(id).getRecipient().getId()).isEqualTo(owner.getId());
    }

    @Test
    void ownerCanReadAndDeleteOwnNotification() throws Exception {
        Long id = notification(owner);
        mvc.perform(post("/notifications/{id}/read", id).with(as(owner)).with(csrf()))
                .andExpect(redirectedUrl("/notifications")).andExpect(flash().attributeExists("success"));
        Notification read = reloadNotification(id);
        assertThat(read.isRead()).isTrue();
        assertThat(read.getReadAt()).isNotNull();
        mvc.perform(post("/notifications/{id}/delete", id).with(as(owner)).with(csrf()))
                .andExpect(redirectedUrl("/notifications")).andExpect(flash().attributeExists("success"));
        em.flush(); em.clear();
        assertThat(notifications.findById(id)).isEmpty();
    }

    @Test
    void reopenedRequestRemainsVisibleInBothBoardsUntilWorkResumes() throws Exception {
        long id = requestService.createRequest("Regression reboot", RequestCategory.SOFTWARE, Priority.MEDIUM, owner).getId();
        requestService.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        change(id, technician, RequestStatus.IN_PROGRESS);
        // Add resolution notes before resolving (required by business rule)
        requestService.addResolutionNotes(id, "Issue resolved during regression test", technician);
        change(id, technician, RequestStatus.RESOLVED);
        change(id, owner, RequestStatus.REOPENED);
        em.flush(); em.clear();
        assertThat(requests.findById(id).orElseThrow().getStatus()).isEqualTo(RequestStatus.REOPENED);
        for (String path : new String[]{"/kanban", "/dashboard"}) {
            String html = mvc.perform(get(path).with(as(manager))).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(column(html, "col-reopened")).contains("href=\"/requests/" + id + "\"");
            assertThat(column(html, "col-resolved")).doesNotContain("href=\"/requests/" + id + "\"");
        }
        change(id, technician, RequestStatus.IN_PROGRESS);
        for (String path : new String[]{"/kanban", "/dashboard"}) {
            String html = mvc.perform(get(path).with(as(manager))).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(column(html, "col-reopened")).doesNotContain("href=\"/requests/" + id + "\"");
            assertThat(column(html, "col-progress")).contains("href=\"/requests/" + id + "\"");
        }
    }

    @Test
    void oversizedDashboardPageIsActuallyClamped() throws Exception {
        Object page = mvc.perform(get("/dashboard").param("page", "-100").param("size", "9999").with(as(manager)))
                .andExpect(status().isOk()).andReturn().getModelAndView().getModel().get("allRequests");
        assertThat(page).isInstanceOf(Page.class);
        assertThat(((Page<?>) page).getNumber()).isZero();
        assertThat(((Page<?>) page).getSize()).isEqualTo(50);
    }

    @Test
    void authenticatedUnknownRouteReturns404() throws Exception {
        mvc.perform(get("/regression-route-that-does-not-exist").with(as(owner)))
                .andExpect(status().isNotFound());
    }

    private void change(long id, User actor, RequestStatus status) throws Exception {
        mvc.perform(post("/requests/{id}/status", id).with(as(actor)).with(csrf())
                        .param("status", status.name()))
                .andExpect(redirectedUrl("/requests/" + id)).andExpect(flash().attributeExists("success"));
    }

    private String column(String html, String id) {
        int start = html.indexOf("aria-labelledby=\"" + id + "\"");
        assertThat(start).as("Board column %s must exist", id).isGreaterThanOrEqualTo(0);
        int end = html.indexOf("</section>", start);
        assertThat(end).isGreaterThan(start);
        return html.substring(start, end);
    }
}
