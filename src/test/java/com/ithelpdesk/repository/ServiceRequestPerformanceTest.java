package com.ithelpdesk.repository;

import com.ithelpdesk.model.Priority;
import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.ServiceRequest;
import com.ithelpdesk.model.User;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.properties.hibernate.session.events.log=false"
})
@ActiveProfiles("test")
class ServiceRequestPerformanceTest {
    private static final int SAMPLES = 30;
    private static final double P95_BUDGET_MS = 500;

    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    private User technician;

    @BeforeEach
    void seedQueue() {
        User requester = new User("perf.employee", "test-password", "Requester", Role.EMPLOYEE);
        technician = new User("perf.technician", "test-password", "Technician", Role.TECHNICIAN);
        entityManager.persist(requester);
        entityManager.persist(technician);
        entityManager.flush();
        // H2 provides deterministic timestamps without sleeps or fixture files.
        jdbc.update("""
                INSERT INTO service_requests (description, status, priority, category, sla_status,
                                              created_at, requester_id, assigned_technician_id)
                SELECT 'Ticket ' || x, 'OPEN', CASE WHEN MOD(x, 2) = 0 THEN 'HIGH' ELSE 'LOW' END,
                       'NETWORK', 'ON_TRACK', DATEADD('SECOND', x, TIMESTAMP '2026-01-01 00:00:00'), ?,
                       CASE WHEN MOD(x, 5) = 0 THEN NULL ELSE ? END
                FROM SYSTEM_RANGE(1, 1000)
                """, requester.getId(), technician.getId());
    }

    @Test
    void filteredPageHasBoundedQueryCost() {
        measure("filtered", () -> requests.findByFilters(RequestStatus.OPEN, Priority.HIGH,
                null, null, PageRequest.of(10, 20)), 500, "Ticket 600");
    }

    @Test
    void technicianQueueHasBoundedQueryCost() {
        measure("technician", () -> requests.findByAssignedTechnicianOrderByCreatedAtDesc(
                technician, PageRequest.of(10, 20)), 800, "Ticket 749");
    }

    private void measure(String scenario, Supplier<Page<ServiceRequest>> query, int total, String first) {
        Statistics stats = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        for (int i = 0; i < 5; i++) {
            entityManager.clear();
            query.get();
        }

        double[] elapsed = new double[SAMPLES];
        long maxStatements = 0;
        for (int i = 0; i < SAMPLES; i++) {
            entityManager.clear();
            long before = stats.getPrepareStatementCount();
            long start = System.nanoTime();
            Page<ServiceRequest> page = query.get();
            elapsed[i] = (System.nanoTime() - start) / 1_000_000.0;
            maxStatements = Math.max(maxStatements, stats.getPrepareStatementCount() - before);
            assertThat(page.getTotalElements()).isEqualTo(total);
            assertThat(page.getContent()).hasSize(20);
            assertThat(page.getContent().get(0).getDescription()).isEqualTo(first);
        }

        Arrays.sort(elapsed);
        double p95 = elapsed[(int) Math.ceil(SAMPLES * 0.95) - 1];
        System.out.printf(java.util.Locale.ROOT, "PERF %s p95=%.2f ms, max SQL=%d%n", scenario, p95, maxStatements);
        // Page content, total count and at most two distinct user associations.
        assertThat(maxStatements).isLessThanOrEqualTo(4L);
        assertThat(p95).isLessThan(P95_BUDGET_MS);
    }
}
