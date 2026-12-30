package com.ithelpdesk.monitoring;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.ServiceRequestService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;

import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:monitoring",
        "management.server.port=0"
})
@AutoConfigureObservability(tracing = false)
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class MonitoringIntegrationTest {

    @LocalServerPort int appPort;
    @LocalManagementPort int managementPort;
    @Autowired TestRestTemplate http;
    @Autowired UserRepository users;
    @Autowired ServiceRequestService requests;
    @Autowired AuthenticationManager authenticationManager;

    private ResponseEntity<String> actuator(String path) {
        return http.getForEntity("http://localhost:" + managementPort + "/actuator" + path, String.class);
    }

    /** Yönlendirmeleri izlemeden istek atar. */
    private HttpURLConnection request(int port, String path, String requestId) throws Exception {
        HttpURLConnection connection =
                (HttpURLConnection) URI.create("http://localhost:" + port + path).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        if (requestId != null) {
            connection.setRequestProperty("X-Request-Id", requestId);
        }
        connection.getResponseCode();
        return connection;
    }

    @Test
    void readinessIncludesDatabase() {
        ResponseEntity<String> response = actuator("/health/readiness");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"db\"", "\"readinessState\"");
    }

    @Test
    void sensitiveEndpointsAreNotExposed() throws Exception {
        for (String path : new String[]{"/env", "/heapdump", "/configprops", "/loggers"}) {
            assertThat(request(managementPort, "/actuator" + path, null).getResponseCode()).as(path).isEqualTo(302);
        }
    }

    @Test
    void actuatorIsNotServedOnApplicationPort() throws Exception {
        HttpURLConnection response = request(appPort, "/actuator/prometheus", null);
        assertThat(response.getResponseCode()).isEqualTo(302);
        assertThat(response.getHeaderField("Location")).endsWith("/login");
    }

    /** CVE-2026-59414: a trailing slash may bypass EndpointRequest. It must then meet the login rule. */
    @Test
    void trailingSlashDoesNotOpenProtectedPaths() throws Exception {
        for (String path : new String[]{"/env/", "/heapdump/", "/configprops/", "/loggers/"}) {
            assertThat(request(managementPort, "/actuator" + path, null).getResponseCode()).as(path).isEqualTo(302);
        }
        assertThat(request(appPort, "/actuator/prometheus/", null).getResponseCode()).isEqualTo(302);
        assertThat(request(appPort, "/manager/users/", null).getResponseCode()).isEqualTo(302);
    }

    @Test
    void prometheusReportsRequestCounts() {
        User requester = users.save(new User("metrics.user", "x", "Metrik Kullanıcı", Role.EMPLOYEE));
        requests.createRequest("Yazıcı çalışmıyor", RequestCategory.HARDWARE, Priority.LOW, requester);

        assertThat(actuator("/prometheus").getBody())
                .containsPattern("helpdesk_requests\\{[^}]*status=\"OPEN\"[^}]*} 1\\.0")
                .containsPattern("helpdesk_requests_active\\{[^}]*sla=\"ON_TRACK\"[^}]*} 1\\.0")
                .containsPattern("helpdesk_requests_active\\{[^}]*sla=\"BREACHED\"[^}]*} 0\\.0");
    }

    @Test
    void keepsValidRequestIdAndLogsItWithoutQueryString(CapturedOutput output) throws Exception {
        HttpURLConnection response = request(appPort, "/login?secret=gizli", "test-id-1");

        assertThat(response.getHeaderField("X-Request-Id")).isEqualTo("test-id-1");
        // Satır yanıt gönderildikten sonra yazılır, bu yüzden beklenir.
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(output).containsPattern("\\[test-id-1].*GET /login 200 \\d+ms"));
        assertThat(output).doesNotContain("gizli");
    }

    @Test
    void replacesUnsafeRequestId() throws Exception {
        assertThat(request(appPort, "/login", "bad id [x]").getHeaderField("X-Request-Id")).matches("[0-9a-f-]{36}");
    }

    @Test
    void failedLoginIsLoggedWithoutUsername(CapturedOutput output) {
        assertThatThrownBy(() -> authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken("typed-secret", "wrong")))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(output).contains("login failed reason=BadCredentialsException").doesNotContain("typed-secret");
    }
}
