package com.ithelpdesk.monitoring;

import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.SlaStatus;
import com.ithelpdesk.repository.ServiceRequestRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Talep sayılarını metrik olarak sunar. Değerler, metrikler her okunduğunda veritabanından sayılır. */
@Component
public class HelpdeskMetrics implements MeterBinder {

    private static final Set<RequestStatus> ACTIVE =
            Set.of(RequestStatus.OPEN, RequestStatus.IN_PROGRESS, RequestStatus.REOPENED);

    private final ServiceRequestRepository requests;

    public HelpdeskMetrics(ServiceRequestRepository requests) {
        this.requests = requests;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        for (RequestStatus status : RequestStatus.values()) {
            Gauge.builder("helpdesk.requests", requests, r -> r.countByStatus(status))
                    .description("Duruma göre talep sayısı")
                    .tag("status", status.name())
                    .register(registry);
        }
        for (SlaStatus sla : new SlaStatus[]{SlaStatus.ON_TRACK, SlaStatus.AT_RISK, SlaStatus.BREACHED}) {
            Gauge.builder("helpdesk.requests.active", requests, r -> r.countBySlaStatusAndStatusIn(sla, ACTIVE))
                    .description("SLA durumuna göre çözülmemiş talep sayısı")
                    .tag("sla", sla.name())
                    .register(registry);
        }
    }
}
