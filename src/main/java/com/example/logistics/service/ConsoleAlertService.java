package com.example.logistics.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.example.logistics.domain.IncidentReport;

import java.util.Locale;

@Service
public class ConsoleAlertService {

    private static final Logger log = LoggerFactory.getLogger(ConsoleAlertService.class);
    private static final String FAILURE_MARKER = "SIMULATE_ALERT_FAILURE";

    public void sendRedAlert(IncidentReport incident) {
        if (incident.getDescription().toUpperCase(Locale.ROOT).contains(FAILURE_MARKER)) {
            throw new AlertDeliveryException(
                    "Console alert device is busy (simulated failure), incidentId="
                            + incident.getId());
        }

        log.error("""

                +============================================================+
                |                 RED ALERT - LOGISTICS INCIDENT              |
                +============================================================+
                | Incident ID : {}
                | Order code  : {}
                | Plate       : {}
                | Urgency     : {}
                | Time        : {}
                | Description : {}
                +============================================================+
                """,
                incident.getId(),
                incident.getOrderCode(),
                incident.getLicensePlate(),
                incident.getUrgency(),
                incident.getIncidentTime(),
                incident.getDescription());
    }
}
