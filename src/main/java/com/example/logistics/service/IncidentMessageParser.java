package com.example.logistics.service;

import org.springframework.stereotype.Component;
import com.example.logistics.domain.IncidentReport;
import com.example.logistics.domain.Urgency;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class IncidentMessageParser {

    public IncidentReport parse(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            throw new IllegalArgumentException("Raw incident message must not be blank");
        }

        Map<String, String> fields = Arrays.stream(rawMessage.split(";"))
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .map(part -> part.split("=", 2))
                .filter(pair -> pair.length == 2)
                .collect(Collectors.toMap(
                        pair -> pair[0].trim().toUpperCase(Locale.ROOT),
                        pair -> pair[1].trim(),
                        (first, replacement) -> replacement));

        String orderCode = required(fields, "ORDER");
        String licensePlate = required(fields, "PLATE");
        String description = required(fields, "DESCRIPTION");

        Urgency urgency;
        try {
            urgency = Urgency.valueOf(required(fields, "URGENCY")
                    .toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "URGENCY must be LOW, MEDIUM, HIGH or CRITICAL", exception);
        }

        LocalDateTime incidentTime;
        try {
            incidentTime = LocalDateTime.parse(required(fields, "TIME"));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "TIME must use ISO format yyyy-MM-dd'T'HH:mm:ss", exception);
        }

        return new IncidentReport(
                orderCode, licensePlate, urgency, description, incidentTime);
    }

    private static String required(Map<String, String> fields, String key) {
        String value = fields.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required field: " + key);
        }
        return value;
    }
}
