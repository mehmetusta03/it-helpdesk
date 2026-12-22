package com.ithelpdesk.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Üretim ayarı: API_DOCS_ENABLED=false. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:openapi-off", "API_DOCS_ENABLED=false"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDisabledTest {
    @Autowired MockMvc mvc;

    @Test
    @WithMockUser
    void docsAreNotServedWhenDisabled() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
    }
}
