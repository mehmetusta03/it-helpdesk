package com.ithelpdesk.service;

import com.ithelpdesk.exception.InvalidTransitionException;
import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.AuditLogRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.support.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Core business rules of the request workflow, checked against the real services and database
 * with a controlled clock.
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WorkflowRulesTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 2, 9, 0);

    @TestConfiguration
    static class ClockConfig {
        @Bean @Primary MutableClock testClock() { return new MutableClock(); }
    }

    @Autowired MutableClock clock;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired ServiceRequestService service;
    @Autowired CommentService commentService;
    @Autowired AuditLogRepository audit;
    @Autowired EntityManager em;

    private User owner, otherEmployee, technician, otherTechnician, manager;

    @BeforeEach
    void setUp() {
        clock.set(START);
        owner = users.save(new User("rule.owner", "test-pass", "Olcay Owner", Role.EMPLOYEE));
        otherEmployee = users.save(new User("rule.other", "test-pass", "Deniz Other", Role.EMPLOYEE));
        technician = users.save(new User("rule.tech", "test-pass", "Teo Tech", Role.TECHNICIAN));
        otherTechnician = users.save(new User("rule.tech2", "test-pass", "Tuna Tech", Role.TECHNICIAN));
        manager = users.save(new User("rule.manager", "test-pass", "Mira Manager", Role.MANAGER));
    }

    /** HIGH priority: 8 hours to resolve. */
    private Long assignedRequest() {
        Long id = service.createRequest("Secret printer problem", RequestCategory.HARDWARE, Priority.HIGH, owner).getId();
        service.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        return id;
    }

    private ServiceRequest change(Long id, RequestStatus target, User actor) {
        return service.changeStatus(id, target, actor.getRole(), actor);
    }

    private ServiceRequest reload(Long id) {
        em.flush();
        em.clear();
        return requests.findById(id).orElseThrow();
    }

    private Long inProgressRequest() {
        Long id = assignedRequest();
        change(id, RequestStatus.IN_PROGRESS, technician);
        return id;
    }

    private Long resolvedRequest() throws Exception {
        Long id = inProgressRequest();
        postNotes(id, technician);
        change(id, RequestStatus.RESOLVED, technician);
        return id;
    }

    // --- Controlled clock ---

    @Test
    void deadlineIsCalculatedFromTheApplicationClock() {
        ServiceRequest request = reload(assignedRequest());

        assertThat(request.getCreatedAt()).isEqualTo(START);
        assertThat(request.getSlaDeadline()).isEqualTo(START.plusHours(8));
    }

    @Test
    void resolvingExactlyAtTheDeadlineMeetsTheSla() throws Exception {
        Long id = inProgressRequest();
        postNotes(id, technician);
        clock.advance(Duration.ofHours(8));
        change(id, RequestStatus.RESOLVED, technician);

        ServiceRequest request = reload(id);
        assertThat(request.getResolvedAt()).isEqualTo(START.plusHours(8));
        assertThat(request.getSlaStatus()).isEqualTo(SlaStatus.MET);
    }

    @Test
    void resolvingOneSecondAfterTheDeadlineBreachesTheSla() throws Exception {
        Long id = inProgressRequest();
        postNotes(id, technician);
        clock.advance(Duration.ofHours(8).plusSeconds(1));
        change(id, RequestStatus.RESOLVED, technician);

        assertThat(reload(id).getSlaStatus()).isEqualTo(SlaStatus.BREACHED);
    }

    @Test
    void refreshMarksTheRequestAtRiskExactlyAt75PercentOfTheSla() {
        Long id = assignedRequest();
        clock.advance(Duration.ofHours(6).minusMinutes(1));
        service.refreshSlaStatuses();
        assertThat(reload(id).getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);

        clock.advance(Duration.ofMinutes(1));
        service.refreshSlaStatuses();
        assertThat(reload(id).getSlaStatus()).isEqualTo(SlaStatus.AT_RISK);
    }

    // --- Transition permissions ---

    @Test
    void technicianCannotStartARequestAssignedToSomeoneElse() {
        Long id = assignedRequest();

        assertThatThrownBy(() -> change(id, RequestStatus.IN_PROGRESS, otherTechnician))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThat(reload(id).getStatus()).isEqualTo(RequestStatus.OPEN);
    }

    @Test
    void technicianCannotStartAnUnassignedRequest() {
        Long id = service.createRequest("No owner yet", RequestCategory.ACCESS, Priority.LOW, owner).getId();

        assertThatThrownBy(() -> change(id, RequestStatus.IN_PROGRESS, technician))
                .isInstanceOf(UnauthorizedActionException.class);
    }

    @Test
    void technicianCannotResolveARequestAssignedToSomeoneElse() throws Exception {
        Long id = inProgressRequest();
        postNotes(id, technician);

        assertThatThrownBy(() -> change(id, RequestStatus.RESOLVED, otherTechnician))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThat(reload(id).getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);
    }

    @Test
    void onlyTheRequesterOrAManagerCanCloseAResolvedRequest() throws Exception {
        Long id = resolvedRequest();

        for (User actor : List.of(otherEmployee, technician, otherTechnician)) {
            assertThatThrownBy(() -> change(id, RequestStatus.CLOSED, actor))
                    .as(actor.getUsername()).isInstanceOf(UnauthorizedActionException.class);
        }
        assertThat(change(id, RequestStatus.CLOSED, owner).getStatus()).isEqualTo(RequestStatus.CLOSED);
        assertThat(change(resolvedRequest(), RequestStatus.CLOSED, manager).getStatus()).isEqualTo(RequestStatus.CLOSED);
    }

    @Test
    void onlyTheRequesterOrAManagerCanReopenAResolvedRequest() throws Exception {
        Long id = resolvedRequest();

        for (User actor : List.of(otherEmployee, technician, otherTechnician)) {
            assertThatThrownBy(() -> change(id, RequestStatus.REOPENED, actor))
                    .as(actor.getUsername()).isInstanceOf(UnauthorizedActionException.class);
        }
        assertThat(change(id, RequestStatus.REOPENED, owner).getStatus()).isEqualTo(RequestStatus.REOPENED);
        assertThat(change(resolvedRequest(), RequestStatus.REOPENED, manager).getStatus()).isEqualTo(RequestStatus.REOPENED);
    }

    @Test
    void managerCanStartWorkOnAnyRequest() {
        assertThat(change(assignedRequest(), RequestStatus.IN_PROGRESS, manager).getStatus())
                .isEqualTo(RequestStatus.IN_PROGRESS);
    }

    @Test
    void onlyTheAssignedTechnicianOrAManagerCanWriteResolutionNotes() throws Exception {
        Long id = inProgressRequest();

        postNotes(id, otherTechnician).andExpect(flash().attributeExists("error"));
        assertThat(reload(id).getResolutionNotes()).isNull();
        postNotes(id, technician).andExpect(flash().attributeExists("success"));
        postNotes(id, manager).andExpect(flash().attributeExists("success"));
        assertThat(reload(id).getResolutionNotes()).isEqualTo("Note by rule.manager");
    }

    private ResultActions postNotes(Long id, User actor) throws Exception {
        return mvc.perform(post("/requests/{id}/resolve", id).with(as(actor)).with(csrf())
                .param("resolutionNotes", "Note by " + actor.getUsername()));
    }

    private RequestPostProcessor as(User actor) {
        return user(actor.getUsername()).roles(actor.getRole().name());
    }

    // --- Who can see a request ---

    @Test
    void employeeCannotOpenAnotherEmployeesRequest() throws Exception {
        Long id = assignedRequest();

        mvc.perform(get("/requests/{id}", id).with(as(otherEmployee)))
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(content().string(not(containsString("Secret printer problem"))));
    }

    @Test
    void requesterTechniciansAndManagersCanOpenTheRequest() throws Exception {
        Long id = assignedRequest();

        for (User viewer : List.of(owner, technician, otherTechnician, manager)) {
            mvc.perform(get("/requests/{id}", id).with(as(viewer)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Secret printer problem")));
        }
    }

    @Test
    void employeeCannotCommentOnAnotherEmployeesRequest() throws Exception {
        Long id = assignedRequest();

        mvc.perform(post("/requests/{id}/comments", id).with(as(otherEmployee)).with(csrf())
                        .param("content", "I should not be here"))
                .andExpect(flash().attributeExists("error"));
        assertThat(commentService.getCommentCount(requests.findById(id).orElseThrow())).isZero();
    }

    @Test
    void boardsShowEmployeesOnlyTheirOwnRequests() throws Exception {
        String link = "href=\"/requests/" + assignedRequest() + "\"";

        for (String board : List.of("/kanban", "/dashboard")) {
            mvc.perform(get(board).with(as(otherEmployee))).andExpect(status().isOk())
                    .andExpect(content().string(not(containsString(link))));
            for (User viewer : List.of(owner, otherTechnician, manager)) {
                mvc.perform(get(board).with(as(viewer))).andExpect(status().isOk())
                        .andExpect(content().string(containsString(link)));
            }
        }
    }

    // --- Resolution criteria ---

    @Test
    void requestCannotBeResolvedWithoutAResolutionNote() {
        Long id = inProgressRequest();

        for (User actor : List.of(technician, manager)) {
            assertThatThrownBy(() -> change(id, RequestStatus.RESOLVED, actor))
                    .as(actor.getUsername()).isInstanceOf(InvalidTransitionException.class);
        }
        ServiceRequest request = reload(id);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);
        assertThat(request.getResolvedAt()).isNull();
    }

    @Test
    void blankResolutionNoteIsRejected() throws Exception {
        Long id = inProgressRequest();

        mvc.perform(post("/requests/{id}/resolve", id).with(as(technician)).with(csrf())
                        .param("resolutionNotes", "   "))
                .andExpect(flash().attributeExists("error"));
        assertThat(reload(id).getResolutionNotes()).isNull();
    }

    @Test
    void reopenedRequestNeedsANewResolutionNoteAndTheOldOneStaysInTheAuditLog() throws Exception {
        Long id = resolvedRequest();
        change(id, RequestStatus.REOPENED, owner);
        change(id, RequestStatus.IN_PROGRESS, technician);

        assertThatThrownBy(() -> change(id, RequestStatus.RESOLVED, technician))
                .isInstanceOf(InvalidTransitionException.class);
        assertThat(audit.findByActionOrderByPerformedAtDesc(AuditAction.REQUEST_REOPENED))
                .singleElement().satisfies(entry -> assertThat(entry.getDetails()).contains("Note by rule.tech"));
    }

    @Test
    void savingAResolutionNoteIsAudited() throws Exception {
        Long id = inProgressRequest();
        postNotes(id, technician);

        assertThat(audit.findByActionOrderByPerformedAtDesc(AuditAction.RESOLUTION_ADDED))
                .singleElement().satisfies(entry -> {
                    assertThat(entry.getEntityId()).isEqualTo(id);
                    assertThat(entry.getPerformedBy()).isEqualTo(technician);
                });
    }

    // --- Reopening limit ---

    private void reopenAndResolveAgain(Long id) throws Exception {
        change(id, RequestStatus.REOPENED, owner);
        change(id, RequestStatus.IN_PROGRESS, technician);
        postNotes(id, technician);
        change(id, RequestStatus.RESOLVED, technician);
    }

    @Test
    void requestCannotBeReopenedMoreOftenThanTheLimit() throws Exception {
        Long id = resolvedRequest();
        for (int i = 0; i < StatusTransitionService.MAX_REOPENINGS; i++) {
            reopenAndResolveAgain(id);
        }

        for (User actor : List.of(owner, manager)) {
            assertThatThrownBy(() -> change(id, RequestStatus.REOPENED, actor))
                    .as(actor.getUsername()).isInstanceOf(InvalidTransitionException.class);
        }
        assertThat(reload(id).getStatus()).isEqualTo(RequestStatus.RESOLVED);
        assertThat(change(id, RequestStatus.CLOSED, owner).getStatus()).isEqualTo(RequestStatus.CLOSED);
    }

    @Test
    void detailPageStopsOfferingReopenedAtTheLimit() throws Exception {
        String option = "<option value=\"REOPENED\"";
        Long id = resolvedRequest();
        for (int i = 1; i < StatusTransitionService.MAX_REOPENINGS; i++) {
            reopenAndResolveAgain(id);
        }
        mvc.perform(get("/requests/{id}", id).with(as(owner)))
                .andExpect(content().string(containsString(option)));

        reopenAndResolveAgain(id);
        mvc.perform(get("/requests/{id}", id).with(as(owner)))
                .andExpect(content().string(not(containsString(option))));
    }

    // --- First response deadline ---

    private void assertResponseStatus(Long id, SlaStatus expected) throws Exception {
        mvc.perform(get("/requests/{id}", id).with(as(manager)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("responseStatus", expected));
    }

    private void comment(Long id, User author, boolean internal) {
        commentService.addComment(requests.findById(id).orElseThrow(), author, "Looking into it", internal);
    }

    @Test
    void unansweredRequestBreachesItsResponseDeadlineOneSecondAfterIt() throws Exception {
        Map<Priority, Duration> limits = Map.of(
                Priority.CRITICAL, Duration.ofMinutes(30),
                Priority.HIGH, Duration.ofHours(1),
                Priority.MEDIUM, Duration.ofHours(4),
                Priority.LOW, Duration.ofHours(8));

        for (var limit : limits.entrySet()) {
            clock.set(START);
            Long id = service.createRequest("Waiting", RequestCategory.NETWORK, limit.getKey(), owner).getId();
            clock.advance(limit.getValue());
            assertResponseStatus(id, SlaStatus.ON_TRACK);
            clock.advance(Duration.ofSeconds(1));
            assertResponseStatus(id, SlaStatus.BREACHED);
        }
    }

    @Test
    void startingWorkExactlyAtTheResponseDeadlineMeetsIt() throws Exception {
        Long id = assignedRequest();
        clock.advance(Duration.ofHours(1));
        change(id, RequestStatus.IN_PROGRESS, technician);
        clock.advance(Duration.ofHours(5));

        assertResponseStatus(id, SlaStatus.MET);
    }

    @Test
    void startingWorkAfterTheResponseDeadlineStaysBreached() throws Exception {
        Long id = assignedRequest();
        clock.advance(Duration.ofHours(1).plusSeconds(1));
        change(id, RequestStatus.IN_PROGRESS, technician);

        assertResponseStatus(id, SlaStatus.BREACHED);
    }

    @Test
    void onlyAPublicCommentFromSupportStaffCountsAsTheFirstResponse() throws Exception {
        Long id = assignedRequest();
        comment(id, owner, false);
        comment(id, technician, true);
        assertResponseStatus(id, SlaStatus.ON_TRACK);

        comment(id, technician, false);
        assertResponseStatus(id, SlaStatus.MET);

        clock.advance(Duration.ofHours(2));
        comment(id, manager, false);
        assertResponseStatus(id, SlaStatus.MET);
    }

    @Test
    void aTechnicianCannotAnswerTheirOwnRequest() throws Exception {
        Long id = service.createRequest("My own laptop", RequestCategory.HARDWARE, Priority.HIGH, technician).getId();
        comment(id, technician, false);

        assertResponseStatus(id, SlaStatus.ON_TRACK);
    }
}
