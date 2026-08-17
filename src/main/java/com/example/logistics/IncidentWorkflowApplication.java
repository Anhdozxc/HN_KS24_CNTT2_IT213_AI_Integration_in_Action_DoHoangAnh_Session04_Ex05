package com.example.logistics;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import com.example.logistics.domain.IncidentReport;
import com.example.logistics.repository.IncidentReportRepository;
import com.example.logistics.service.IncidentETLService;

@SpringBootApplication
public class IncidentWorkflowApplication {

    public static void main(String[] args) {
        SpringApplication.run(IncidentWorkflowApplication.class, args);
    }

    @Bean
    CommandLineRunner demonstrateWorkflow(
            IncidentETLService etlService,
            IncidentReportRepository repository) {
        return args -> {
            repository.deleteAll();

            String successfulMessage = "ORDER=ORD-1001; PLATE=29A-123.45; URGENCY=HIGH; "
                    + "DESCRIPTION=Xe hong lop tren cao toc; TIME=2026-08-17T09:15:00";
            String failedMessage = "ORDER=ORD-1002; PLATE=30G-678.90; URGENCY=CRITICAL; "
                    + "DESCRIPTION=SIMULATE_ALERT_FAILURE - Mat phanh; TIME=2026-08-17T09:20:00";

            etlService.process(successfulMessage);
            etlService.process(failedMessage);

            System.out.println();
            System.out.println("================ DATABASE RESULT ================");
            repository.findAll().forEach(IncidentWorkflowApplication::printResult);
            System.out.println("=================================================");
        };
    }

    private static void printResult(IncidentReport report) {
        System.out.printf(
                "id=%d | order=%s | urgency=%s | notificationStatus=%s%n",
                report.getId(),
                report.getOrderCode(),
                report.getUrgency(),
                report.getNotificationStatus());
    }
}
