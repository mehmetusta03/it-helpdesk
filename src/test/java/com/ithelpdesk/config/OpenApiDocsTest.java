package com.ithelpdesk.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:openapi")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocsTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;

    private JsonNode docs() throws Exception {
        String body = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return json.readTree(body);
    }

    @Test
    void docsRequireLogin() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser
    void swaggerUiIsServed() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    /** Yeni bir controller metodu @Operation olmadan eklenirse bu test hangisinin eksik olduğunu söyler. */
    @Test
    @WithMockUser
    void everyControllerEndpointIsDocumented() throws Exception {
        JsonNode paths = docs().get("paths");

        mappings.getHandlerMethods().forEach((info, handler) -> {
            if (!handler.getBeanType().getPackageName().startsWith("com.ithelpdesk")) {
                return;
            }
            for (String path : info.getPatternValues()) {
                info.getMethodsCondition().getMethods().forEach(method -> assertThat(
                        paths.path(path).path(method.name().toLowerCase()).path("summary").asText())
                        .as("%s %s", method, path)
                        .isNotBlank());
            }
        });
        assertThat(paths.has("/login")).isTrue();
        assertThat(paths.at("/~1login/post/summary").asText()).isNotBlank();
        assertThat(paths.at("/~1logout/post/summary").asText()).isNotBlank();
    }

    @Test
    @WithMockUser
    void postFieldsAreDocumentedAsFormDataWithCsrf() throws Exception {
        JsonNode operation = docs().at("/paths/~1requests~1{id}~1comments/post");

        assertThat(operation.get("parameters")).hasSize(1);
        assertThat(operation.at("/parameters/0/name").asText()).isEqualTo("id");
        JsonNode form = operation.at("/requestBody/content/application~1x-www-form-urlencoded/schema");
        assertThat(form.get("properties").fieldNames()).toIterable()
                .containsExactlyInAnyOrder("content", "internal", "_csrf");
        assertThat(form.get("required")).extracting(JsonNode::asText)
                .containsExactlyInAnyOrder("content", "_csrf");
        assertThat(operation.get("responses").fieldNames()).toIterable().containsExactly("302", "403");
    }

    @Test
    @WithMockUser
    void onlyLoginAndRegisterAreDocumentedAsPublic() throws Exception {
        docs().get("paths").fields().forEachRemaining(path -> path.getValue().fields().forEachRemaining(operation ->
                assertThat(operation.getValue().has("security"))
                        .as("%s %s", operation.getKey(), path.getKey())
                        .isEqualTo(!path.getKey().equals("/login") && !path.getKey().equals("/register"))));
    }
}
