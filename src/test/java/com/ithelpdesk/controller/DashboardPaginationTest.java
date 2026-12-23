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

import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DashboardPaginationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ServiceRequestRepository requestRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User manager;

    @BeforeEach
    void setUp() {
        requestRepository.deleteAll();
        userRepository.deleteAll();

        manager = new User("manager", passwordEncoder.encode("pass"), "Manager User", Role.MANAGER);
        userRepository.save(manager);

        // Create 15 test requests for pagination
        for (int i = 0; i < 15; i++) {
            ServiceRequest sr = new ServiceRequest();
            sr.setDescription("Test request " + i);
            sr.setCategory(RequestCategory.HARDWARE);
            sr.setPriority(Priority.MEDIUM);
            sr.setRequester(manager);
            sr.setStatus(RequestStatus.OPEN);
            sr.setSlaStatus(SlaStatus.ON_TRACK);
            sr.setSlaDeadline(LocalDateTime.now().plusHours(24));
            requestRepository.save(sr);
        }
    }

    @Test
    void dashboardWithDefaultPagination() throws Exception {
        mockMvc.perform(get("/dashboard")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("allRequests"));
    }

    @Test
    void dashboardWithCustomPageSize() throws Exception {
        mockMvc.perform(get("/dashboard")
                        .param("page", "0")
                        .param("size", "5")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("allRequests"));
    }

    @Test
    void dashboardSecondPage() throws Exception {
        mockMvc.perform(get("/dashboard")
                        .param("page", "1")
                        .param("size", "10")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("allRequests"));
    }

    @Test
    void employeeDashboardShowsPaginatedRequests() throws Exception {
        User employee = new User("employee", passwordEncoder.encode("pass"), "Employee User", Role.EMPLOYEE);
        userRepository.save(employee);

        mockMvc.perform(get("/dashboard")
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("myRequests"));
    }

    @Test
    void technicianDashboardShowsPaginatedRequests() throws Exception {
        User tech = new User("tech", passwordEncoder.encode("pass"), "Tech User", Role.TECHNICIAN);
        userRepository.save(tech);

        mockMvc.perform(get("/dashboard")
                        .with(user("tech").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("assignedRequests"));
    }
}
