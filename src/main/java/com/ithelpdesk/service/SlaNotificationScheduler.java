package com.ithelpdesk.service;

import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@Profile("!test")
public class SlaNotificationScheduler {
    private final ServiceRequestService requests;

    public SlaNotificationScheduler(ServiceRequestService requests) {
        this.requests = requests;
    }

    @Scheduled(fixedDelayString = "${helpdesk.sla.refresh-ms:60000}")
    public void refresh() {
        requests.refreshSlaStatuses();
    }
}
