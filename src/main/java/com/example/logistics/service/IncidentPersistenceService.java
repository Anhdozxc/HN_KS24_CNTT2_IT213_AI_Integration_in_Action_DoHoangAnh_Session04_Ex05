package com.example.logistics.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.example.logistics.domain.IncidentReport;
import com.example.logistics.repository.IncidentReportRepository;

@Service
public class IncidentPersistenceService {

    private final IncidentReportRepository repository;

    public IncidentPersistenceService(IncidentReportRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IncidentReport savePhaseOne(IncidentReport report) {
        return repository.saveAndFlush(report);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSuccessPhaseTwo(Long incidentId) {
        IncidentReport report = findRequired(incidentId);
        report.markNotificationSuccess();
        repository.saveAndFlush(report);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailedPhaseTwo(Long incidentId, String errorMessage) {
        IncidentReport report = findRequired(incidentId);
        report.markNotificationFailed(errorMessage);
        repository.saveAndFlush(report);
    }

    private IncidentReport findRequired(Long incidentId) {
        return repository.findById(incidentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Incident not found: " + incidentId));
    }
}
