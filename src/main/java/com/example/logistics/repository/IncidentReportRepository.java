package com.example.logistics.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.logistics.domain.IncidentReport;

public interface IncidentReportRepository extends JpaRepository<IncidentReport, Long> {
}
