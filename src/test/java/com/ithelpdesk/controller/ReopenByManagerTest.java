package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.AuditLogRepository;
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

/** KAN-45, CR-12: after three reopenings only a manager may reopen a request. */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReopenByManagerTest {
    private static final String HINT = "Bu talep 3 kez yeniden açıldı. Sorun sürüyorsa yalnızca yönetici yeniden açabilir.";
    private static final String REOPEN_OPTION = "<option value=\"REOPENED\"";
    private static final String CLOSE_OPTION = "<option value=\"CLOSED\"";

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired AuditLogRepository audits;
    @Autowired ServiceRequestService service;

    private User owner, manager;
    private Long id;

    @BeforeEach
    void setUp() {
        owner = users.save(new User("reopen.owner", "test-pass", "Request Owner", Role.EMPLOYEE));
        manager = users.save(new User("reopen.manager", "test-pass", "Team Lead", Role.MANAGER));
        id = service.createRequest("VPN connection drops", RequestCategory.NETWORK, Priority.HIGH, owner).getId();
    }

    @Test
    void requesterMayReopenForTheThirdTime() throws Exception {
        resolvedAfter(2);
        assertThat(pageOf(owner)).contains(REOPEN_OPTION).doesNotContain(HINT);
        reopen(owner, "success");
        assertThat(stored().getStatus()).isEqualTo(RequestStatus.REOPENED);
        assertThat(stored().getReopenCount()).isEqualTo(3);
    }

    @Test
    void requesterCannotReopenForTheFourthTime() throws Exception {
        resolvedAfter(3);
        mvc.perform(post("/requests/{id}/status", id).with(as(owner)).with(csrf()).param("status", "REOPENED"))
                .andExpect(redirectedUrl("/requests/" + id))
                .andExpect(flash().attribute("error", HINT));
        assertThat(stored().getStatus()).isEqualTo(RequestStatus.RESOLVED);
        assertThat(stored().getReopenCount()).isEqualTo(3);
    }

    @Test
    void requesterSeesWhoCanReopenAndMayStillClose() throws Exception {
        resolvedAfter(3);
        assertThat(pageOf(owner)).contains(HINT, CLOSE_OPTION).doesNotContain(REOPEN_OPTION);
    }

    @Test
    void managerMayReopenAfterTheLimit() throws Exception {
        resolvedAfter(3);
        assertThat(pageOf(manager)).contains(REOPEN_OPTION).doesNotContain(HINT);
        reopen(manager, "success");
        assertThat(stored().getStatus()).isEqualTo(RequestStatus.REOPENED);
        assertThat(stored().getReopenCount()).isEqualTo(4);
        assertThat(audits.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("ServiceRequest", id))
                .anyMatch(log -> log.getAction() == AuditAction.REQUEST_REOPENED
                        && log.getPerformedBy().getId().equals(manager.getId()));
    }

    private void resolvedAfter(int reopenCount) {
        ServiceRequest request = stored();
        request.setStatus(RequestStatus.RESOLVED);
        request.setResolutionNotes("Restarted the VPN client");
        request.setReopenCount(reopenCount);
        requests.saveAndFlush(request);
    }

    private void reopen(User actor, String expectedFlash) throws Exception {
        mvc.perform(post("/requests/{id}/status", id).with(as(actor)).with(csrf()).param("status", "REOPENED"))
                .andExpect(redirectedUrl("/requests/" + id))
                .andExpect(flash().attributeExists(expectedFlash));
    }

    private String pageOf(User actor) throws Exception {
        return mvc.perform(get("/requests/{id}", id).with(as(actor)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private ServiceRequest stored() {
        return requests.findById(id).orElseThrow();
    }

    /** Signs in as the user, with an own address so that the shared rate limit does not affect the test. */
    private RequestPostProcessor as(User actor) {
        RequestPostProcessor login = user(actor.getUsername()).roles(actor.getRole().name());
        return (MockHttpServletRequest request) -> {
            request.setRemoteAddr("10.45.12.1");
            return login.postProcessRequest(request);
        };
    }
}
