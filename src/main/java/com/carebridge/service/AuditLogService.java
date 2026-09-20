package com.carebridge.service;

import com.carebridge.model.AuditLog;

import java.util.ArrayList;
import java.util.List;

public class AuditLogService {

    private List<AuditLog> logs =
            new ArrayList<>();

    public void record(
            int logId,
            int actorId,
            String actorRole,
            String action,
            String details) {

        logs.add(
                new AuditLog(
                        logId,
                        actorId,
                        actorRole,
                        action,
                        details
                )
        );
    }

    public List<AuditLog> getAllLogs() {

        return logs;
    }

    public List<AuditLog> getLogsByActor(
            int actorId) {

        List<AuditLog> result =
                new ArrayList<>();

        for (AuditLog log : logs) {

            if (log.getActorId() == actorId) {
                result.add(log);
            }
        }

        return result;
    }
}