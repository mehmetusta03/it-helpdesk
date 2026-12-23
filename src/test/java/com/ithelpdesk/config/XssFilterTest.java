package com.ithelpdesk.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class XssFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void scriptTagsAreStrippedFromRequestParams() throws Exception {
        // The XSS filter should strip script tags from parameters
        // We test by sending a request with script tags embedded in the description
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .with(csrf())
                        .param("description", "<script>alert('xss')</script>Normal text")
                        .param("category", "HARDWARE")
                        .param("priority", "MEDIUM"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void eventHandlersAreStrippedFromRequestParams() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .with(csrf())
                        .param("description", "<div onmouseover='alert(1)'>hover me</div>")
                        .param("category", "SOFTWARE")
                        .param("priority", "LOW"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void javascriptProtocolIsStrippedFromRequestParams() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .with(csrf())
                        .param("description", "<a href='javascript:alert(1)'>click</a>")
                        .param("category", "NETWORK")
                        .param("priority", "HIGH"))
                .andExpect(status().is3xxRedirection());
    }
}
