package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.AuditLogRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.ServiceRequestService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** KAN-46: a status form must not overwrite a request changed since the page was opened. */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ConcurrentEditTest {

    private static final String CONFLICT_MESSAGE = "Talep bu sırada değişti, sayfayı yenileyin";
    private static final Pattern HIDDEN_VERSION = Pattern.compile(
            "(?is)<input\\b(?=[^>]*\\btype=\"hidden\")(?=[^>]*\\bname=\"version\")"
                    + "(?=[^>]*\\bvalue=\"([0-9]+)\")[^>]*>");

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired AuditLogRepository audits;
    @Autowired ServiceRequestService service;
    @Autowired EntityManager entityManager;

    private User owner, technician, manager;
    private Long id;

    @BeforeEach
    void setUp() {
        owner = users.save(new User("concurrent.owner", "test-pass", "Request Owner", Role.EMPLOYEE));
        technician = users.save(new User("concurrent.tech", "test-pass", "Assigned Tech", Role.TECHNICIAN));
        manager = users.save(new User("concurrent.manager", "test-pass", "Team Lead", Role.MANAGER));
        id = service.createRequest("Laptop repair", RequestCategory.HARDWARE, Priority.HIGH, owner).getId();
        service.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        flushAndClear();
    }

    @Test
    void oldResolutionCannotBeClosedAfterRequestIsResolvedAgain() throws Exception {
        legacyChange(technician, RequestStatus.IN_PROGRESS);
        writeResolution("First repair");
        legacyChange(technician, RequestStatus.RESOLVED);
        String oldVersion = openedStatusForm(owner).submittedVersion();

        legacyChange(manager, RequestStatus.REOPENED);
        legacyChange(technician, RequestStatus.IN_PROGRESS);
        writeResolution("Second repair");
        legacyChange(technician, RequestStatus.RESOLVED);

        submitStatus(owner, RequestStatus.CLOSED, oldVersion);
        assertAll(
                () -> assertThat(stored().getStatus()).isEqualTo(RequestStatus.RESOLVED),
                () -> assertThat(stored().getResolutionNotes()).isEqualTo("Second repair")
        );
    }

    @Test
    void technicianCannotChangeStatusAfterManagerChangesPriority() throws Exception {
        String oldVersion = openedStatusForm(technician).submittedVersion();
        changePriority();

        submitStatus(technician, RequestStatus.IN_PROGRESS, oldVersion);
        assertAll(
                () -> assertThat(stored().getStatus()).isEqualTo(RequestStatus.OPEN),
                () -> assertThat(stored().getPriority()).isEqualTo(Priority.CRITICAL)
        );
    }

    @Test
    void staleStatusFormShowsReloadMessageAndDoesNotLogStatusChange() throws Exception {
        StatusForm oldPage = openedStatusForm(technician);
        changePriority();
        long before = statusChangeCount();

        MvcResult result = submitStatus(technician, RequestStatus.IN_PROGRESS, oldPage.submittedVersion());
        assertAll(
                () -> assertThat(result.getFlashMap().get("error")).as("reload message")
                        .isInstanceOf(String.class),
                () -> assertThat(result.getFlashMap().get("error"))
                        .asString().contains(CONFLICT_MESSAGE),
                () -> assertThat((Map<String, Object>) result.getFlashMap()).doesNotContainKey("success"),
                () -> assertThat(statusChangeCount()).as("status change audit entries").isEqualTo(before),
                () -> assertThat(oldPage.hiddenVersion()).as("version in the rendered status form").isPresent()
        );
    }

    @Test
    void refreshingThePageAllowsTheSameStatusChangeToBeRetried() throws Exception {
        String oldVersion = openedStatusForm(technician).submittedVersion();
        changePriority();
        submitStatus(technician, RequestStatus.IN_PROGRESS, oldVersion);

        String currentVersion = openedStatusForm(technician).submittedVersion();
        MvcResult result = submitStatus(technician, RequestStatus.IN_PROGRESS, currentVersion);
        assertAll(
                () -> assertThat((Map<String, Object>) result.getFlashMap()).containsKey("success").doesNotContainKey("error"),
                () -> assertThat(stored().getStatus()).isEqualTo(RequestStatus.IN_PROGRESS),
                () -> assertThat(stored().getPriority()).isEqualTo(Priority.CRITICAL)
        );
    }

    @Test
    void unchangedPageAllowsNormalStatusChange() throws Exception {
        String version = openedStatusForm(technician).submittedVersion();
        MvcResult result = submitStatus(technician, RequestStatus.IN_PROGRESS, version);

        assertThat((Map<String, Object>) result.getFlashMap()).containsKey("success").doesNotContainKey("error");
        assertThat(stored().getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);
    }

    private StatusForm openedStatusForm(User actor) throws Exception {
        String html = mvc.perform(get("/requests/{id}", id).with(as(actor)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Pattern statusForm = Pattern.compile(
                "(?is)<form\\b[^>]*action=\"/requests/" + id + "/status\"[^>]*>(.*?)</form>");
        Matcher form = statusForm.matcher(html);
        assertThat(form.find()).as("rendered status form").isTrue();
        Matcher version = HIDDEN_VERSION.matcher(form.group(1));
        return new StatusForm(version.find() ? Optional.of(version.group(1)) : Optional.empty());
    }

    private record StatusForm(Optional<String> hiddenVersion) {
        // Before the feature exists, simulate a browser sending the initial version (0).
        // The separate stale-form test also requires a real hidden field after implementation.
        String submittedVersion() {
            return hiddenVersion.orElse("0");
        }
    }

    private MvcResult submitStatus(User actor, RequestStatus target, String version) throws Exception {
        MockHttpServletRequestBuilder request = post("/requests/{id}/status", id)
                .with(as(actor)).with(csrf()).param("status", target.name());
        if (version != null) {
            request.param("version", version);
        }
        MvcResult result = mvc.perform(request)
                .andExpect(redirectedUrl("/requests/" + id)).andReturn();
        flushAndClear();
        return result;
    }

    private void legacyChange(User actor, RequestStatus target) throws Exception {
        // Existing clients that omit the version must continue to work.
        assertThat((Map<String, Object>) submitStatus(actor, target, null).getFlashMap()).containsKey("success");
    }

    private void writeResolution(String notes) throws Exception {
        mvc.perform(post("/requests/{id}/resolve", id).with(as(technician)).with(csrf())
                        .param("resolutionNotes", notes))
                .andExpect(redirectedUrl("/requests/" + id))
                .andExpect(flash().attributeExists("success"));
        flushAndClear();
    }

    private void changePriority() throws Exception {
        mvc.perform(post("/requests/{id}/priority", id).with(as(manager)).with(csrf())
                        .param("priority", Priority.CRITICAL.name()).param("deadline", "KEEP"))
                .andExpect(redirectedUrl("/requests/" + id))
                .andExpect(flash().attributeExists("success"));
        flushAndClear();
    }

    private long statusChangeCount() {
        return audits.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("ServiceRequest", id)
                .stream().filter(log -> log.getAction() == AuditAction.STATUS_CHANGED).count();
    }

    private ServiceRequest stored() {
        return requests.findById(id).orElseThrow();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private RequestPostProcessor as(User actor) {
        RequestPostProcessor login = user(actor.getUsername()).roles(actor.getRole().name());
        return (MockHttpServletRequest request) -> {
            request.setRemoteAddr("10.46.46.1");
            return login.postProcessRequest(request);
        };
    }
}
