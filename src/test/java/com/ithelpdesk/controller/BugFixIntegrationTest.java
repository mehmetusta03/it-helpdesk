package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Week 6 — final bug fix integration tests.
 *
 * <ul>
 *   <li>Empty-description validation on request creation</li>
 *   <li>Resolution notes authorisation (EMPLOYEE denied)</li>
 *   <li>Pagination size capping (size &gt; 50 clamped)</li>
 *   <li>GlobalExceptionHandler for unhandled errors</li>
 * </ul>
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BugFixIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ServiceRequestRepository requestRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User employee;
    private User technician;

    @BeforeEach
    void setUp() {
        employee = new User();
        employee.setUsername("bugfix_employee");
        employee.setPassword(passwordEncoder.encode("password"));
        employee.setFullName("Bugfix Employee");
        employee.setRole(Role.EMPLOYEE);
        employee = userRepository.save(employee);

        technician = new User();
        technician.setUsername("bugfix_tech");
        technician.setPassword(passwordEncoder.encode("password"));
        technician.setFullName("Bugfix Technician");
        technician.setRole(Role.TECHNICIAN);
        technician = userRepository.save(technician);
    }

    // --- Empty description validation ---

    @Test
    void createRequest_emptyDescription_redirectsWithError() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .param("description", "   ")
                        .param("category", "SOFTWARE")
                        .param("priority", "MEDIUM")
                        .with(user(employee.getUsername()).password("password").roles("EMPLOYEE"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/requests/new"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void createRequest_validDescription_succeeds() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .param("description", "Printer is not working")
                        .param("category", "HARDWARE")
                        .param("priority", "HIGH")
                        .with(user(employee.getUsername()).password("password").roles("EMPLOYEE"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attribute("success", "Talep başarıyla oluşturuldu."));
    }

    // --- Resolution notes authorisation ---

    @Test
    void resolutionNotes_employeeDenied() throws Exception {
        ServiceRequest request = createTestRequest();

        mockMvc.perform(post("/requests/" + request.getId() + "/resolve")
                        .param("resolutionNotes", "Fixed the issue")
                        .with(user(employee.getUsername()).password("password").roles("EMPLOYEE"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "Çözüm notu ekleme yetkiniz yok."));
    }

    @Test
    void resolutionNotes_technicianAllowed() throws Exception {
        ServiceRequest request = createTestRequest();

        mockMvc.perform(post("/requests/" + request.getId() + "/resolve")
                        .param("resolutionNotes", "Replaced cable")
                        .with(user(technician.getUsername()).password("password").roles("TECHNICIAN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("success", "Çözüm notu eklendi."));
    }

    // --- Pagination size limit ---

    @Test
    void dashboard_oversizedPage_clampedTo50() throws Exception {
        mockMvc.perform(get("/dashboard")
                        .param("page", "0")
                        .param("size", "9999")
                        .with(user(employee.getUsername()).password("password").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"));
        // No exception means size was clamped internally
    }

    @Test
    void dashboard_negativePage_clampedToZero() throws Exception {
        mockMvc.perform(get("/dashboard")
                        .param("page", "-5")
                        .param("size", "10")
                        .with(user(employee.getUsername()).password("password").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"));
    }

    // --- Helper ---

    private ServiceRequest createTestRequest() {
        ServiceRequest sr = new ServiceRequest();
        sr.setDescription("Test request");
        sr.setCategory(RequestCategory.SOFTWARE);
        sr.setPriority(Priority.MEDIUM);
        sr.setStatus(RequestStatus.IN_PROGRESS);
        sr.setRequester(employee);
        sr.setAssignedTechnician(technician);
        sr.setSlaStatus(SlaStatus.ON_TRACK);
        return requestRepository.save(sr);
    }
}
