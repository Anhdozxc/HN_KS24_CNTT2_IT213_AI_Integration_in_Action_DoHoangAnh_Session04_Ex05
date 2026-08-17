package com.example.logistics.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.example.logistics.domain.IncidentReport;

@Service
public class IncidentETLService {

    private static final Logger log = LoggerFactory.getLogger(IncidentETLService.class);

    private final IncidentMessageParser parser;
    private final IncidentPersistenceService persistenceService;
    private final ConsoleAlertService consoleAlertService;

    public IncidentETLService(
            IncidentMessageParser parser,
            IncidentPersistenceService persistenceService,
            ConsoleAlertService consoleAlertService) {
        this.parser = parser;
        this.persistenceService = persistenceService;
        this.consoleAlertService = consoleAlertService;
    }

    public IncidentReport process(String rawMessage) {
        log.info("ETL received raw incident message: {}", rawMessage);

        IncidentReport extractedReport = parser.parse(rawMessage);

        // Phase 1 is committed before any unreliable notification work starts.
        IncidentReport savedReport = persistenceService.savePhaseOne(extractedReport);
        log.info(
                "PHASE 1 COMMITTED - incidentId={}, orderCode={}, notificationStatus={}",
                savedReport.getId(),
                savedReport.getOrderCode(),
                savedReport.getNotificationStatus());

        if (!savedReport.getUrgency().requiresAlert()) {
            log.info(
                    "Alert not required - incidentId={}, urgency={}, status=NOT_REQUIRED",
                    savedReport.getId(),
                    savedReport.getUrgency());
            return savedReport;
        }

        try {
            consoleAlertService.sendRedAlert(savedReport);
            persistenceService.markSuccessPhaseTwo(savedReport.getId());
            log.info(
                    "PHASE 2 COMMITTED - incidentId={}, notificationStatus=SUCCESS",
                    savedReport.getId());
        } catch (Exception alertException) {
            log.error(
                    "ALERT DELIVERY FAILED - incidentId={}; phase 1 data remains committed",
                    savedReport.getId(),
                    alertException);

            try {
                persistenceService.markFailedPhaseTwo(
                        savedReport.getId(), alertException.getMessage());
                log.info(
                        "PHASE 2 COMMITTED - incidentId={}, notificationStatus=FAILED",
                        savedReport.getId());
            } catch (Exception statusUpdateException) {
                log.error(
                        "Could not persist FAILED status - incidentId={}; manual DB check required",
                        savedReport.getId(),
                        statusUpdateException);
            }
        }

        return savedReport;
    }
}
