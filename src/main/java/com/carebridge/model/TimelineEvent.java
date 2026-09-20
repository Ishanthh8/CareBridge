package com.carebridge.model;

import java.time.LocalDateTime;

public class TimelineEvent {

    private int eventId;
    private int patientId;
    private String eventType;
    private String description;
    private LocalDateTime createdAt;

    public TimelineEvent(
            int eventId,
            int patientId,
            String eventType,
            String description) {

        this.eventId = eventId;
        this.patientId = patientId;
        this.eventType = eventType;
        this.description = description;
        this.createdAt = LocalDateTime.now();
    }

    public int getEventId() {
        return eventId;
    }

    public int getPatientId() {
        return patientId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}