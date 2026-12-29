package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.CommentRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.ServiceRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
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

/** KAN-35 and KAN-36: who may see a request and who may change it. */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RequestAccessIntegrationTest {
    private static final String SECRET = "Payroll laptop does not start";

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired CommentRepository comments;
    @Autowired ServiceRequestService service;

    private User owner, otherEmployee, assigned, otherTechnician, manager;
    private Long id;

    @BeforeEach
    void setUp() {
        owner = users.save(new User("access.owner", "test-pass", "Request Owner", Role.EMPLOYEE));
        otherEmployee = users.save(new User("access.other", "test-pass", "Other Employee", Role.EMPLOYEE));
        assigned = users.save(new User("access.tech", "test-pass", "Assigned Tech", Role.TECHNICIAN));
        otherTechnician = users.save(new User("access.tech2", "test-pass", "Other Tech", Role.TECHNICIAN));
        manager = users.save(new User("access.manager", "test-pass", "Team Lead", Role.MANAGER));
        id = service.createRequest(SECRET, RequestCategory.HARDWARE, Priority.HIGH, owner).getId();
        service.assignTechnician(id, assigned.getId(), Role.MANAGER, manager);
    }

    /** Signs in as the user, with an own address so that the shared rate limit does not affect the test. */
    private RequestPostProcessor as(User actor) {
        RequestPostProcessor login = user(actor.getUsername()).roles(actor.getRole().name());
        return (MockHttpServletRequest request) -> {
            request.setRemoteAddr("10.35.36.1");
            return login.postProcessRequest(request);
        };
    }

    private RequestStatus storedStatus() {
        return requests.findById(id).orElseThrow().getStatus();
    }

    private void prepare(RequestStatus status, String notes) {
        ServiceRequest request = requests.findById(id).orElseThrow();
        request.setStatus(status);
        request.setResolutionNotes(notes);
        requests.saveAndFlush(request);
    }

    private void change(User actor, RequestStatus target, String expectedFlash) throws Exception {
        mvc.perform(post("/requests/{id}/status", id).with(as(actor)).with(csrf()).param("status", target.name()))
                .andExpect(redirectedUrl("/requests/" + id))
                .andExpect(flash().attributeExists(expectedFlash));
    }

    // --- KAN-35: status changes ---

    @Test
    void technicianWhoIsNotAssignedCannotStartWork() throws Exception {
        change(otherTechnician, RequestStatus.IN_PROGRESS, "error");
        assertThat(storedStatus()).isEqualTo(RequestStatus.OPEN);
    }

    @Test
    void technicianWhoIsNotAssignedCannotResolve() throws Exception {
        prepare(RequestStatus.IN_PROGRESS, "Replaced the battery");
        change(otherTechnician, RequestStatus.RESOLVED, "error");
        assertThat(storedStatus()).isEqualTo(RequestStatus.IN_PROGRESS);
    }

    @Test
    void anotherEmployeeCannotCloseOrReopen() throws Exception {
        prepare(RequestStatus.RESOLVED, "Replaced the battery");
        change(otherEmployee, RequestStatus.CLOSED, "error");
        change(otherEmployee, RequestStatus.REOPENED, "error");
        assertThat(storedStatus()).isEqualTo(RequestStatus.RESOLVED);
    }

    @Test
    void assignedTechnicianCannotCloseTheirOwnWork() throws Exception {
        prepare(RequestStatus.RESOLVED, "Replaced the battery");
        change(assigned, RequestStatus.CLOSED, "error");
        assertThat(storedStatus()).isEqualTo(RequestStatus.RESOLVED);
    }

    @Test
    void technicianWhoIsNotAssignedCannotWriteTheResolutionNote() throws Exception {
        mvc.perform(post("/requests/{id}/resolve", id).with(as(otherTechnician)).with(csrf())
                        .param("resolutionNotes", "Not my request"))
                .andExpect(redirectedUrl("/requests/" + id)).andExpect(flash().attributeExists("error"));
        assertThat(requests.findById(id).orElseThrow().getResolutionNotes()).isNull();
    }

    @Test
    void assignedTechnicianWorksAndRequesterDecides() throws Exception {
        change(assigned, RequestStatus.IN_PROGRESS, "success");
        mvc.perform(post("/requests/{id}/resolve", id).with(as(assigned)).with(csrf())
                        .param("resolutionNotes", "Replaced the battery"))
                .andExpect(flash().attributeExists("success"));
        change(assigned, RequestStatus.RESOLVED, "success");
        change(owner, RequestStatus.CLOSED, "success");
        assertThat(storedStatus()).isEqualTo(RequestStatus.CLOSED);
    }

    @Test
    void managerMayActOnEveryRequest() throws Exception {
        change(manager, RequestStatus.IN_PROGRESS, "success");
        prepare(RequestStatus.IN_PROGRESS, "Replaced the battery");
        change(manager, RequestStatus.RESOLVED, "success");
        change(manager, RequestStatus.REOPENED, "success");
        assertThat(storedStatus()).isEqualTo(RequestStatus.REOPENED);
    }

    // --- KAN-36: visibility ---

    @Test
    void anotherEmployeeCannotOpenTheRequest() throws Exception {
        String body = mvc.perform(get("/requests/{id}", id).with(as(otherEmployee)))
                .andExpect(redirectedUrl("/dashboard")).andExpect(flash().attributeExists("error"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(SECRET);
    }

    @Test
    void anotherEmployeeCannotComment() throws Exception {
        mvc.perform(post("/requests/{id}/comments", id).with(as(otherEmployee)).with(csrf())
                        .param("content", "Curious colleague"))
                .andExpect(redirectedUrl("/dashboard")).andExpect(flash().attributeExists("error"));
        assertThat(comments.count()).isZero();
    }

    @Test
    void requesterTechniciansAndManagerCanOpenTheRequest() throws Exception {
        for (User viewer : new User[]{owner, assigned, otherTechnician, manager}) {
            String html = mvc.perform(get("/requests/{id}", id).with(as(viewer)))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(html).as(viewer.getUsername()).contains(SECRET);
        }
    }

    @Test
    void employeeBoardsShowOnlyOwnRequests() throws Exception {
        String link = "href=\"/requests/" + id + "\"";
        for (String path : new String[]{"/kanban", "/dashboard"}) {
            assertThat(page(path, owner)).as(path).contains(link);
            assertThat(page(path, otherTechnician)).as(path).contains(link);
            assertThat(page(path, otherEmployee)).as(path).doesNotContain(link).doesNotContain(SECRET);
        }
    }

    // --- The page offers only what the user may do ---

    @Test
    void detailPageOffersOnlyAllowedActions() throws Exception {
        assertThat(page("/requests/" + id, assigned)).contains("value=\"IN_PROGRESS\"").contains("id=\"resolutionNotes\"");
        assertThat(page("/requests/" + id, otherTechnician))
                .doesNotContain("id=\"status\"").doesNotContain("id=\"resolutionNotes\"");
        prepare(RequestStatus.RESOLVED, "Replaced the battery");
        assertThat(page("/requests/" + id, owner)).contains("value=\"CLOSED\"").contains("value=\"REOPENED\"");
        assertThat(page("/requests/" + id, assigned)).doesNotContain("id=\"status\"");
    }

    private String page(String path, User viewer) throws Exception {
        return mvc.perform(get(path).with(as(viewer))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }
}
