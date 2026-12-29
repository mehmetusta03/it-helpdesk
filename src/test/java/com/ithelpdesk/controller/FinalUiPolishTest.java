package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.ServiceRequestService;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Week 6 final UI polish: Turkish labels on screen, English values in forms, styled 404 page. */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FinalUiPolishTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestService requests;

    private User employee;
    private User manager;
    private Long requestId;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("polish.employee", "test-pass", "Pelin Çalışan", Role.EMPLOYEE));
        manager = users.save(new User("polish.manager", "test-pass", "Mert Yönetici", Role.MANAGER));
        requestId = requests.createRequest("VPN bağlanmıyor", RequestCategory.NETWORK, Priority.CRITICAL, employee)
                .getId();
    }

    private RequestPostProcessor as(User actor) {
        return user(actor.getUsername()).roles(actor.getRole().name());
    }

    private String html(String url, User actor) throws Exception {
        return mvc.perform(get(url).with(as(actor))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void requestDetailShowsTurkishLabels() throws Exception {
        String page = html("/requests/" + requestId, manager);
        assertThat(page).contains(">Kritik<").contains(">Ağ<").contains(">Açık<").contains(">Zamanında<")
                .contains(">Talep Oluşturuldu<")       // audit action
                .contains("data-action=\"REQUEST_CREATED\"")
                .doesNotContain(">CRITICAL<").doesNotContain(">NETWORK<").doesNotContain(">ON_TRACK<");
        // Status options are translated but still submit the enum name.
        assertThat(page).contains("value=\"IN_PROGRESS\">Devam Ediyor</option>");
    }

    @Test
    void navbarAndKanbanUseTurkishLabels() throws Exception {
        String kanban = html("/kanban", employee);
        assertThat(kanban).contains("class=\"nav-role\">Çalışan<").contains(">Kritik<").contains(">Ağ<");
        assertThat(html("/dashboard", manager)).contains("class=\"nav-role\">Yönetici<");
    }

    @Test
    void formsKeepEnumValues() throws Exception {
        String form = html("/requests/new", employee);
        assertThat(form).contains("value=\"HARDWARE\">Donanım</option>")
                .contains("value=\"CRITICAL\">Kritik (SLA: 4 saat)</option>");
        String register = mvc.perform(get("/register")).andReturn().getResponse().getContentAsString();
        assertThat(register).doesNotContain("name=\"role\""); // every registration is an EMPLOYEE
        String accounts = html("/manager/users", manager);
        assertThat(accounts).contains("value=\"TECHNICIAN\">Teknisyen</option>");
    }

    @Test
    void reportsTranslateChartAndTables() throws Exception {
        String reports = html("/manager/reports", manager);
        assertThat(reports).contains("class=\"chart-label\">Açık<").contains(">Kritik<").contains(">Ağ<");
    }

    @Test
    void unknownPageShowsStyledNotFoundPage() throws Exception {
        String page = mvc.perform(get("/olmayan-sayfa").with(as(employee)))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains("<html lang=\"tr\"").contains("Sayfa bulunamadı")
                .contains("href=\"/dashboard\"");
    }
}
