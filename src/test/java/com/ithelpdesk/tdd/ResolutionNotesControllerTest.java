package com.ithelpdesk.tdd;

import com.ithelpdesk.controller.ServiceRequestController;
import com.ithelpdesk.model.*;
import com.ithelpdesk.service.AuditLogService;
import com.ithelpdesk.service.CommentService;
import com.ithelpdesk.service.ServiceRequestService;
import com.ithelpdesk.service.StatusTransitionService;
import com.ithelpdesk.service.UserService;
import com.ithelpdesk.exception.InvalidTransitionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TDD Cycle #5 — Resolution Notes Enforcement at Controller Level (Mehmet Usta)
 *
 * RED:   Test expects status change to RESOLVED to show error when service throws
 * GREEN: Controller properly catches InvalidTransitionException and shows flash error
 * REFACTOR: Error message is user-friendly and consistent with existing error handling
 */
@WebMvcTest(ServiceRequestController.class)
@DisplayName("TDD #5: Resolution notes enforcement at controller level")
class ResolutionNotesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean private ServiceRequestService requestService;
    @MockBean private UserService userService;
    @MockBean private AuditLogService auditLogService;
    @MockBean private CommentService commentService;
    @MockBean private StatusTransitionService transitionService;

    @Test
    @WithMockUser(username = "tech1")
    @DisplayName("RED → Changing status to RESOLVED without notes should show error flash")
    void resolveWithoutNotes_shouldShowError() throws Exception {
        User tech = new User("tech1", "pass", "Tech One", Role.TECHNICIAN);
        when(userService.findByUsername("tech1")).thenReturn(Optional.of(tech));
        when(requestService.changeStatus(eq(1L), eq(RequestStatus.RESOLVED), eq(Role.TECHNICIAN), any()))
                .thenThrow(new InvalidTransitionException("Resolution notes are required before resolving a request"));

        mockMvc.perform(post("/requests/1/status")
                        .param("status", "RESOLVED")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/requests/1"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    @WithMockUser(username = "tech1")
    @DisplayName("GREEN → Changing status to RESOLVED with notes should succeed")
    void resolveWithNotes_shouldSucceed() throws Exception {
        User tech = new User("tech1", "pass", "Tech One", Role.TECHNICIAN);
        ServiceRequest resolved = new ServiceRequest();
        resolved.setId(1L);
        resolved.setStatus(RequestStatus.RESOLVED);

        when(userService.findByUsername("tech1")).thenReturn(Optional.of(tech));
        when(requestService.changeStatus(eq(1L), eq(RequestStatus.RESOLVED), eq(Role.TECHNICIAN), any()))
                .thenReturn(resolved);

        mockMvc.perform(post("/requests/1/status")
                        .param("status", "RESOLVED")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/requests/1"))
                .andExpect(flash().attribute("success", "Durum güncellendi."));
    }
}
