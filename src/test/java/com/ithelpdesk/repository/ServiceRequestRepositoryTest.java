package com.ithelpdesk.repository;

import com.ithelpdesk.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class ServiceRequestRepositoryTest {
    @Autowired ServiceRequestRepository requests;
    @Autowired TestEntityManager entityManager;

    private ServiceRequest save(String description, RequestStatus status, Priority priority,
                                RequestCategory category, SlaStatus sla) {
        ServiceRequest request = new ServiceRequest();
        request.setDescription(description);
        request.setStatus(status);
        request.setPriority(priority);
        request.setCategory(category);
        request.setSlaStatus(sla);
        return entityManager.persist(request);
    }

    @Test
    void combinedFiltersReturnOnlyMatchingRowsAcrossPagesInNewestFirstOrder() {
        var oldest = save("first", RequestStatus.OPEN, Priority.HIGH, RequestCategory.NETWORK, SlaStatus.AT_RISK);
        var newest = save("second", RequestStatus.OPEN, Priority.HIGH, RequestCategory.NETWORK, SlaStatus.AT_RISK);
        oldest.setCreatedAt(LocalDateTime.of(2026, 1, 1, 8, 0));
        newest.setCreatedAt(oldest.getCreatedAt().plusHours(1));
        save("status", RequestStatus.IN_PROGRESS, Priority.HIGH, RequestCategory.NETWORK, SlaStatus.AT_RISK);
        save("priority", RequestStatus.OPEN, Priority.LOW, RequestCategory.NETWORK, SlaStatus.AT_RISK);
        save("category", RequestStatus.OPEN, Priority.HIGH, RequestCategory.HARDWARE, SlaStatus.AT_RISK);
        save("SLA", RequestStatus.OPEN, Priority.HIGH, RequestCategory.NETWORK, SlaStatus.ON_TRACK);
        entityManager.flush();
        entityManager.clear();

        var first = requests.findByFilters(RequestStatus.OPEN, Priority.HIGH, RequestCategory.NETWORK,
                SlaStatus.AT_RISK, PageRequest.of(0, 1));
        var second = requests.findByFilters(RequestStatus.OPEN, Priority.HIGH, RequestCategory.NETWORK,
                SlaStatus.AT_RISK, PageRequest.of(1, 1));

        assertThat(first.getTotalElements()).isEqualTo(2);
        assertThat(first.getContent()).extracting(ServiceRequest::getId).containsExactly(newest.getId());
        assertThat(second.getContent()).extracting(ServiceRequest::getId).containsExactly(oldest.getId());
        assertThat(second.isLast()).isTrue();
    }

    @Test
    void optionalFiltersAndActiveSlaCountHandleCompletedAndReopenedRequests() {
        save("reopened", RequestStatus.REOPENED, Priority.HIGH, RequestCategory.ACCESS, SlaStatus.BREACHED);
        save("closed", RequestStatus.CLOSED, Priority.LOW, RequestCategory.SOFTWARE, SlaStatus.BREACHED);
        save("new", RequestStatus.OPEN, Priority.MEDIUM, RequestCategory.NETWORK, SlaStatus.ON_TRACK);

        assertThat(requests.findByFilters(null, null, null, SlaStatus.BREACHED))
                .extracting(ServiceRequest::getDescription).containsExactlyInAnyOrder("closed", "reopened");
        assertThat(requests.countBySlaStatusAndStatusIn(SlaStatus.BREACHED,
                List.of(RequestStatus.OPEN, RequestStatus.IN_PROGRESS, RequestStatus.REOPENED))).isEqualTo(1);
        assertThat(requests.findByFilters(null, null, null, null, PageRequest.of(2, 2)))
                .isEmpty();
    }
}
