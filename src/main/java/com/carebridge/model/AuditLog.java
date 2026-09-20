package com.carebridge.model;

import java.time.LocalDateTime;

public class AuditLog {

    private int logId;
    private int actorId;
    private String actorRole;
    private String action;
    private String details;
    private LocalDateTime timestamp;

    public AuditLog(
            int logId,
            int actorId,
            String actorRole,
            String action,
            String details) {

        this.logId = logId;
        this.actorId = actorId;
        this.actorRole = actorRole;
        this.action = action;
        this.details = details;
        this.timestamp = LocalDateTime.now();
    }

    public int getLogId() {
        return logId;
    }

    public int getActorId() {
        return actorId;
    }

    public String getActorRole() {
        return actorRole;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}