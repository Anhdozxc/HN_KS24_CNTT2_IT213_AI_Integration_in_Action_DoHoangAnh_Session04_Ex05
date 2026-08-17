package com.example.logistics.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "incident_reports")
public class IncidentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_code", nullable = false, length = 50)
    private String orderCode;

    @Column(name = "license_plate", nullable = false, length = 20)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Urgency urgency;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "incident_time", nullable = false)
    private LocalDateTime incidentTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_status", nullable = false, length = 20)
    private NotificationStatus notificationStatus;

    @Column(name = "notification_error", length = 1000)
    private String notificationError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private long version;

    protected IncidentReport() {
    }

    public IncidentReport(
            String orderCode,
            String licensePlate,
            Urgency urgency,
            String description,
            LocalDateTime incidentTime) {
        this.orderCode = orderCode;
        this.licensePlate = licensePlate;
        this.urgency = urgency;
        this.description = description;
        this.incidentTime = incidentTime;
        this.notificationStatus = urgency.requiresAlert()
                ? NotificationStatus.PENDING
                : NotificationStatus.NOT_REQUIRED;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void markNotificationSuccess() {
        requirePendingStatus();
        this.notificationStatus = NotificationStatus.SUCCESS;
        this.notificationError = null;
        this.updatedAt = LocalDateTime.now();
    }

    public void markNotificationFailed(String errorMessage) {
        requirePendingStatus();
        this.notificationStatus = NotificationStatus.FAILED;
        this.notificationError = abbreviate(errorMessage, 1000);
        this.updatedAt = LocalDateTime.now();
    }

    private void requirePendingStatus() {
        if (notificationStatus != NotificationStatus.PENDING) {
            throw new IllegalStateException(
                    "Notification can only be updated from PENDING, current status: "
                            + notificationStatus);
        }
    }

    private static String abbreviate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    public Long getId() {
        return id;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public Urgency getUrgency() {
        return urgency;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getIncidentTime() {
        return incidentTime;
    }

    public NotificationStatus getNotificationStatus() {
        return notificationStatus;
    }

    public String getNotificationError() {
        return notificationError;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
