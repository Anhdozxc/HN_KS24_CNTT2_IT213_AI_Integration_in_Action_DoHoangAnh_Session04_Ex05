package com.example.logistics.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.example.logistics.domain.IncidentReport;
import com.example.logistics.domain.NotificationStatus;
import com.example.logistics.repository.IncidentReportRepository;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.main.web-application-type=none")
class IncidentETLServiceIntegrationTest {

    @Autowired
    private IncidentETLService etlService;

    @Autowired
    private IncidentReportRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void highUrgencyStoresSuccessWhenAlertIsDelivered() {
        IncidentReport processed = etlService.process(
                "ORDER=T-001; PLATE=29A-111.11; URGENCY=HIGH; "
                        + "DESCRIPTION=Engine overheating; TIME=2026-08-17T10:00:00");

        IncidentReport stored = repository.findById(processed.getId()).orElseThrow();

        assertThat(stored.getNotificationStatus()).isEqualTo(NotificationStatus.SUCCESS);
        assertThat(stored.getNotificationError()).isNull();
    }

    @Test
    void criticalUrgencyStillStoresIncidentAndFailedStatusWhenAlertThrows() {
        IncidentReport processed = etlService.process(
                "ORDER=T-002; PLATE=30G-222.22; URGENCY=CRITICAL; "
                        + "DESCRIPTION=SIMULATE_ALERT_FAILURE - Brake failure; "
                        + "TIME=2026-08-17T10:05:00");

        IncidentReport stored = repository.findById(processed.getId()).orElseThrow();

        assertThat(repository.count()).isEqualTo(1);
        assertThat(stored.getOrderCode()).isEqualTo("T-002");
        assertThat(stored.getNotificationStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(stored.getNotificationError()).contains("simulated failure");
    }

    @Test
    void mediumUrgencyDoesNotSendAlert() {
        IncidentReport processed = etlService.process(
                "ORDER=T-003; PLATE=31H-333.33; URGENCY=MEDIUM; "
                        + "DESCRIPTION=Delivery delayed; TIME=2026-08-17T10:10:00");

        IncidentReport stored = repository.findById(processed.getId()).orElseThrow();

        assertThat(stored.getNotificationStatus())
                .isEqualTo(NotificationStatus.NOT_REQUIRED);
    }
}
