package com.example.logistics.domain;

public enum Urgency {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public boolean requiresAlert() {
        return this == HIGH || this == CRITICAL;
    }
}
