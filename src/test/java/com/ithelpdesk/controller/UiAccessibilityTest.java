package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.CommentService;
import com.ithelpdesk.service.NotificationService;
import com.ithelpdesk.service.ServiceRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Week 5: every page renders with the shared layout and keeps its basic accessibility markup
 * (language, skip link, main landmark, one h1, labelled form fields, POST logout).
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UiAccessibilityTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestService requests;
    @Autowired CommentService comments;
    @Autowired NotificationService notifications;

    private User employee;
    private User technician;
    private User manager;
    private Long requestId;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("ui.employee", "test-pass", "Ayşe Çalışan", Role.EMPLOYEE));
        technician = users.save(new User("ui.tech", "test-pass", "Teo Teknisyen", Role.TECHNICIAN));
        manager = users.save(new User("ui.manager", "test-pass", "Mira Yönetici", Role.MANAGER));
        ServiceRequest request = requests.createRequest("Yazıcı çalışmıyor", RequestCategory.HARDWARE,
                Priority.HIGH, employee);
        requestId = request.getId();
        notifications.createNotification(NotificationType.COMMENT_ADDED, "Yeni yorum", "Mesaj", employee, request);
    }

    private RequestPostProcessor as(User actor) {
        return user(actor.getUsername()).roles(actor.getRole().name());
    }

    private String render(String url, User actor) throws Exception {
        ResultActions result = actor == null ? mvc.perform(get(url)) : mvc.perform(get(url).with(as(actor)));
        return result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static int count(String html, String regex) {
        Matcher m = Pattern.compile(regex).matcher(html);
        int n = 0;
        while (m.find()) n++;
        return n;
    }

    private static void assertCommonMarkup(String url, String html) {
        assertThat(html).as(url + " lang").contains("<html lang=\"tr\"");
        assertThat(html).as(url + " main landmark").contains("<main id=\"main\"");
        assertThat(count(html, "<h1[ >]")).as(url + " single h1").isEqualTo(1);
        assertThat(html).as(url + " viewport").contains("name=\"viewport\"");

        // Every input/select/textarea that is shown must have a label (for=id) or aria-label.
        Matcher field = Pattern.compile("<(input|select|textarea)\\b([^>]*)>").matcher(html);
        while (field.find()) {
            String attrs = field.group(2);
            if (attrs.contains("type=\"hidden\"")) continue;
            Matcher id = Pattern.compile("\\bid=\"([^\"]+)\"").matcher(attrs);
            boolean labelled = attrs.contains("aria-label=")
                    || (id.find() && html.contains("for=\"" + id.group(1) + "\""))
                    || isWrappedInLabel(html, field.start());
            assertThat(labelled).as(url + " unlabelled field: " + field.group()).isTrue();
        }
    }

    private static boolean isWrappedInLabel(String html, int fieldStart) {
        int open = html.lastIndexOf("<label", fieldStart);
        int close = html.lastIndexOf("</label>", fieldStart);
        return open > close;
    }

    @Test
    void authenticatedPagesShareAccessibleLayout() throws Exception {
        record Page(String url, User actor) {}
        List<Page> pages = List.of(
                new Page("/dashboard", employee),
                new Page("/dashboard", technician),
                new Page("/dashboard", manager),
                new Page("/kanban", employee),
                new Page("/requests/new", employee),
                new Page("/requests/" + requestId, employee),
                new Page("/requests/" + requestId, manager),
                new Page("/notifications", employee),
                new Page("/profile", employee),
                new Page("/manager/reports", manager),
                new Page("/manager/reports/audit", manager),
                new Page("/manager/users", manager));

        for (Page page : pages) {
            String html = render(page.url(), page.actor());
            assertCommonMarkup(page.url(), html);
            assertThat(html).as(page.url() + " skip link").contains("href=\"#main\"");
            assertThat(html).as(page.url() + " nav label").contains("aria-label=\"Ana menü\"");
            assertThat(html).as(page.url() + " logout is POST").contains("action=\"/logout\" method=\"post\"");
            assertThat(html).as(page.url() + " no GET logout link").doesNotContain("href=\"/logout\"");
            assertThat(html).as(page.url() + " user shown in navbar").contains(page.actor().getFullName());
        }
    }

    @Test
    void publicPagesAreAccessible() throws Exception {
        assertCommonMarkup("/login", render("/login", null));
        assertCommonMarkup("/register", render("/register", null));
        mvc.perform(get("/login").param("expired", ""))
                .andExpect(content().string(containsString("Oturumunuz sona erdi")));
    }

    @Test
    void navbarMarksCurrentPageAndShowsUnreadCountEverywhere() throws Exception {
        String kanban = render("/kanban", employee);
        assertThat(kanban).contains("href=\"/kanban\" aria-current=\"page\" class=\"active\"");
        assertThat(count(kanban, "aria-current=\"page\"")).isEqualTo(1);
        // Unread count used to be missing outside dashboard/notifications.
        assertThat(kanban).contains("<span>1</span><span class=\"sr-only\"> okunmamış</span>");
    }

    @Test
    void managerLinksOnlyForManagers() throws Exception {
        assertThat(render("/dashboard", employee)).doesNotContain("href=\"/manager/reports\"");
        assertThat(render("/kanban", manager)).contains("href=\"/manager/reports\"")
                .contains("href=\"/manager/reports/audit\"");
    }

    @Test
    void dashboardListsRequestsForEveryRoleWithPagination() throws Exception {
        for (int i = 0; i < 11; i++) {
            requests.createRequest("Talep " + i, RequestCategory.SOFTWARE, Priority.LOW, employee);
        }
        String page1 = render("/dashboard", employee);
        assertThat(page1).contains("Taleplerim").contains("Sayfa 1 / 2").contains("href=\"/dashboard?page=1&amp;size=10\"");
        assertThat(render("/dashboard", manager)).contains("Tüm Talepler");
        assertThat(render("/dashboard", technician)).contains("Bana Atanan Talepler")
                .contains("Gösterilecek talep bulunmuyor.");
    }

    @Test
    void destructiveActionsAskForConfirmationAndIconButtonsHaveNames() throws Exception {
        comments.addComment(requests.getById(requestId), employee, "İlk yorum", false);
        assertThat(render("/requests/" + requestId, employee))
                .contains("data-confirm=\"Bu yorum kalıcı olarak silinsin mi?\"");
        assertThat(render("/notifications", employee))
                .contains("data-confirm=\"Bu bildirim silinsin mi?\"")
                .contains("aria-label=\"Sil: Yeni yorum\"")
                .contains("aria-label=\"Okundu işaretle: Yeni yorum\"");
    }

    @Test
    void logoutWorksThroughPostForm() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(as(employee)))
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void staticScriptIsServedWithoutLogin() throws Exception {
        mvc.perform(get("/js/app.js")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-confirm")))
                .andExpect(content().string(not(containsString("TODO"))));
    }
}
